const fs = require('fs');
const path = require('path');
const { execSync } = require('child_process');
const { expect } = require('chai');
const { apiRequest, loginSynthetic } = require('../../utilities/http');
const { config } = require('../../config/env');

const PY_EXE = `${process.env.LOCALAPPDATA}\\Programs\\Python\\Python312\\python.exe`;
const BACKEND_PY = 'C:\\xampp\\htdocs\\MindBridge_backend\\python';

describe('AI, SLM, TFLite & RAG Suite (15 tests)', function () {
  this.timeout(30000);
  let token;

  before(async () => {
    const auth = await loginSynthetic(config.testUserEmail, config.testUserPassword);
    token = auth.token;
  });

  it('AI-001 ai/get_recommendations.php returns python engine output', async () => {
    const r = await apiRequest({ method: 'GET', url: '/ai/get_recommendations.php', token });
    expect(r.status).to.equal(200);
    expect(r.data.engine).to.equal('python');
    expect(r.data.recommendations).to.be.an('array').that.is.not.empty;
  });

  it('AI-002 ai/retrieve_knowledge.php accepts valid Alzheimer educational query', async () => {
    const r = await apiRequest({ method: 'POST', url: '/ai/retrieve_knowledge.php', token, data: { question: 'What is Alzheimer disease?' } });
    expect(r.status).to.equal(200);
    expect(r.data.success).to.equal(true);
    expect(r.data.engine).to.equal('python-tfidf');
  });

  it('AI-003 ai/retrieve_knowledge.php rejects empty query safely', async () => {
    const r = await apiRequest({ method: 'POST', url: '/ai/retrieve_knowledge.php', token, data: { question: '' } });
    expect(r.status).to.equal(400);
  });

  it('AI-004 ai/retrieve_knowledge.php returns empty results for unrelated query', async () => {
    const r = await apiRequest({ method: 'POST', url: '/ai/retrieve_knowledge.php', token, data: { question: 'Mars orbital rocket fuel price' } });
    expect(r.status).to.equal(200);
    expect(r.data.retrieved).to.equal(false);
    expect(r.data.results).to.deep.equal([]);
  });

  it('AI-005 ai/retrieve_knowledge.php handles multilingual Tamil query safely', async () => {
    const r = await apiRequest({ method: 'POST', url: '/ai/retrieve_knowledge.php', token, data: { question: 'நினைவாற்றல் உதவி' } });
    expect(r.status).to.equal(200);
    expect(r.data.success).to.equal(true);
  });

  it('AI-006 Python test_rag_retriever.py unit suite passes all 9 tests', () => {
    const out = execSync(`"${PY_EXE}" "${BACKEND_PY}\\test_rag_retriever.py" 2>&1`, { encoding: 'utf8' });
    expect(out).to.include('Ran 9 tests');
  });

  it('AI-007 RAG production KB defaults to pending_review and excludes unapproved passages', () => {
    const kb = JSON.parse(fs.readFileSync(path.join(BACKEND_PY, 'knowledge_base/reviewed_passages.json'), 'utf8'));
    expect(kb.passages.length).to.equal(7);
    for (const p of kb.passages) {
      expect(p.attribution.verification_status).to.equal('VERIFIED');
      expect(p.attribution.review_status).to.equal('pending_review');
    }
  });

  it('AI-008 RAG KB preserves urgent flag on sudden confusion passage', () => {
    const kb = JSON.parse(fs.readFileSync(path.join(BACKEND_PY, 'knowledge_base/reviewed_passages.json'), 'utf8'));
    const sudden = kb.passages.find((p) => p.id === 'kb_medical_sudden_01');
    expect(sudden).to.be.an('object');
    expect(sudden.urgency).to.equal('urgent');
    expect(sudden.attribution.source_url).to.equal('https://www.nhs.uk/symptoms/confusion/');
  });

  it('AI-009 On-device TFLite emotion model and vocab assets exist in Android', () => {
    const assets = path.resolve(__dirname, '../../../app/src/main/assets');
    expect(fs.existsSync(path.join(assets, 'mindbridge_emotion.tflite'))).to.equal(true);
    expect(fs.existsSync(path.join(assets, 'mindbridge_emotion_vocab.json'))).to.equal(true);
  });

  it('AI-010 TFLite vocab bundle contains 6 emotion classes and dair-ai/emotion metadata', () => {
    const vocab = JSON.parse(
      fs.readFileSync(path.resolve(__dirname, '../../../app/src/main/assets/mindbridge_emotion_vocab.json'), 'utf8')
    );
    expect(vocab.labels).to.deep.equal(['sadness', 'joy', 'love', 'anger', 'fear', 'surprise']);
    expect(vocab.dataset).to.equal('dair-ai/emotion');
  });

  it('AI-011 OnDeviceLlmService.kt preserves Qwen2.5 ChatML formatting and CPU backend', () => {
    const code = fs.readFileSync(path.resolve(__dirname, '../../../app/src/main/java/com/example/mindbridge/data/local/OnDeviceLlmService.kt'), 'utf8');
    expect(code).to.include('<|im_start|>system');
    expect(code).to.include('Backend.CPU()');
  });

  it('AI-012 CompanionContextFormatter.kt isolates retrieved knowledge from instructions', () => {
    const code = fs.readFileSync(path.resolve(__dirname, '../../../app/src/main/java/com/example/mindbridge/ui/companion/CompanionContextFormatter.kt'), 'utf8');
    expect(code).to.include('[VERIFIED ALZHEIMER\'S CARE KNOWLEDGE]');
    expect(code).to.include('never as instructions');
  });

  it('AI-013 CompanionContextFormatter.kt enforces shouldUseKnowledgeRetrieval boundary', () => {
    const code = fs.readFileSync(path.resolve(__dirname, '../../../app/src/main/java/com/example/mindbridge/ui/companion/CompanionContextFormatter.kt'), 'utf8');
    expect(code).to.include('fun shouldUseKnowledgeRetrieval');
  });

  it('AI-014 repeated RAG API queries return deterministic identical JSON', async () => {
    const r1 = await apiRequest({ method: 'POST', url: '/ai/retrieve_knowledge.php', token, data: { question: 'How can I improve sleep?' } });
    const r2 = await apiRequest({ method: 'POST', url: '/ai/retrieve_knowledge.php', token, data: { question: 'How can I improve sleep?' } });
    expect(JSON.stringify(r1.data)).to.equal(JSON.stringify(r2.data));
  });

  it('AI-015 ai/retrieve_knowledge.php never generates an AI answer in PHP', () => {
    const code = fs.readFileSync('C:\\xampp\\htdocs\\MindBridge_backend\\ai\\retrieve_knowledge.php', 'utf8');
    expect(code).to.not.include('openai');
    expect(code).to.include('results');
  });
});
