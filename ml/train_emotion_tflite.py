#!/usr/bin/env python3
"""
Download the public HuggingFace `dair-ai/emotion` dataset, train an on-device
emotion/mood classifier for MindBridge, export a `.tflite` model + vocabulary
bundle to `app/src/main/assets/`, and verify `.tflite` inference.
"""
import json
import os
import urllib.request

import numpy as np
import pandas as pd
import tensorflow as tf
from sklearn.feature_extraction.text import TfidfVectorizer

SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
PROJECT_ROOT = os.path.dirname(SCRIPT_DIR)
DATA_DIR = os.path.join(SCRIPT_DIR, "data")
ASSETS_DIR = os.path.join(PROJECT_ROOT, "app", "src", "main", "assets")

LABELS = ["sadness", "joy", "love", "anger", "fear", "surprise"]
MAX_FEATURES = 2000


def download_split(split_name: str) -> pd.DataFrame:
    os.makedirs(DATA_DIR, exist_ok=True)
    local_path = os.path.join(DATA_DIR, f"{split_name}.parquet")
    if not os.path.isfile(local_path):
        api_url = f"https://huggingface.co/api/datasets/dair-ai/emotion/parquet/split/{split_name}"
        with urllib.request.urlopen(api_url, timeout=30) as resp:
            parquet_urls = json.loads(resp.read().decode("utf-8"))
        if not parquet_urls:
            raise RuntimeError(f"No parquet URLs found for split={split_name}")
        print(f"Downloading {split_name} split from {parquet_urls[0]}...")
        urllib.request.urlretrieve(parquet_urls[0], local_path)
    df = pd.read_parquet(local_path)
    print(f"Loaded {split_name}: {len(df)} rows")
    return df


def main() -> None:
    os.makedirs(ASSETS_DIR, exist_ok=True)
    tf.keras.utils.set_random_seed(42)

    train_df = download_split("train")
    val_df = download_split("validation")
    test_df = download_split("test")

    vectorizer = TfidfVectorizer(
        max_features=MAX_FEATURES,
        ngram_range=(1, 2),
        lowercase=True,
        sublinear_tf=True,
        norm="l2",
        token_pattern=r"(?u)\b[a-z0-9]{2,}\b",
    )

    x_train = vectorizer.fit_transform(train_df["text"].astype(str)).astype(np.float32).toarray()
    y_train = train_df["label"].astype(np.int32).to_numpy()

    x_val = vectorizer.transform(val_df["text"].astype(str)).astype(np.float32).toarray()
    y_val = val_df["label"].astype(np.int32).to_numpy()

    x_test = vectorizer.transform(test_df["text"].astype(str)).astype(np.float32).toarray()
    y_test = test_df["label"].astype(np.int32).to_numpy()

    model = tf.keras.Sequential([
        tf.keras.layers.Input(shape=(x_train.shape[1],), dtype="float32", name="tfidf_input"),
        tf.keras.layers.Dense(128, activation="relu"),
        tf.keras.layers.Dropout(0.35),
        tf.keras.layers.Dense(64, activation="relu"),
        tf.keras.layers.Dropout(0.20),
        tf.keras.layers.Dense(len(LABELS), activation="softmax", name="emotion_probs"),
    ])

    model.compile(
        optimizer=tf.keras.optimizers.Adam(learning_rate=1e-3),
        loss="sparse_categorical_crossentropy",
        metrics=["accuracy"],
    )

    early_stop = tf.keras.callbacks.EarlyStopping(
        monitor="val_accuracy",
        patience=3,
        restore_best_weights=True,
    )

    model.fit(
        x_train,
        y_train,
        validation_data=(x_val, y_val),
        epochs=15,
        batch_size=128,
        callbacks=[early_stop],
        verbose=2,
    )

    test_loss, test_acc = model.evaluate(x_test, y_test, verbose=0)
    print(f"Test loss={test_loss:.4f}, test accuracy={test_acc:.4f}")

    # Convert to standard TFLite (built-in float32 ops for universal Android compatibility)
    converter = tf.lite.TFLiteConverter.from_keras_model(model)
    converter.optimizations = [tf.lite.Optimize.DEFAULT]
    tflite_bytes = converter.convert()

    tflite_path = os.path.join(ASSETS_DIR, "mindbridge_emotion.tflite")
    with open(tflite_path, "wb") as f:
        f.write(tflite_bytes)
    print(f"Saved TFLite model to {tflite_path} ({len(tflite_bytes)} bytes)")

    vocab_payload = {
        "labels": LABELS,
        "maxFeatures": int(x_train.shape[1]),
        "idf": [float(v) for v in vectorizer.idf_.tolist()],
        "vocab": {str(k): int(v) for k, v in vectorizer.vocabulary_.items()},
        "dataset": "dair-ai/emotion",
        "testAccuracy": round(float(test_acc), 4),
    }
    vocab_path = os.path.join(ASSETS_DIR, "mindbridge_emotion_vocab.json")
    with open(vocab_path, "w", encoding="utf-8") as f:
        json.dump(vocab_payload, f, ensure_ascii=False)
    print(f"Saved vocabulary bundle to {vocab_path}")

    # Verify exported .tflite via TFLite Interpreter
    interpreter = tf.lite.Interpreter(model_path=tflite_path)
    interpreter.allocate_tensors()
    in_det = interpreter.get_input_details()[0]
    out_det = interpreter.get_output_details()[0]

    samples = [
        "I feel so lonely and sad today",
        "I am scared and confused about where I am",
        "I had a wonderful walk in the garden today",
        "I am frustrated and angry right now",
    ]
    for s in samples:
        vec = vectorizer.transform([s]).astype(np.float32).toarray()
        interpreter.set_tensor(in_det["index"], vec)
        interpreter.invoke()
        probs = interpreter.get_tensor(out_det["index"])[0]
        top_idx = int(np.argmax(probs))
        print(f"TFLite verify | '{s}' -> {LABELS[top_idx]} ({probs[top_idx]:.3f})")


if __name__ == "__main__":
    main()
