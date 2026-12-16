import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { AlertCircle, ArrowLeft, CheckCircle2, KeyRound, Lock, Mail } from 'lucide-react';
import { Button, Input } from '../components/ui';
import { useToast } from '../hooks/useToast';
import { AuthLayout } from '../layouts/AuthLayout';
import { ApiError } from '../services/apiClient';
import { authService } from '../services/authService';

export function ForgotPasswordPage() {
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [step, setStep] = useState<'request' | 'reset'>('request');
  const [email, setEmail] = useState('');
  const [resetToken, setResetToken] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [infoMessage, setInfoMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const handleRequestReset = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setInfoMessage(null);

    const trimmed = email.trim();
    if (!trimmed || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(trimmed)) {
      setError('Please enter a valid email address.');
      return;
    }

    setIsSubmitting(true);
    try {
      const res = await authService.forgotPassword(trimmed);
      setInfoMessage(res.message || 'If an account exists for that email, a reset token has been generated.');
      if (res.debug_reset_token) {
        setResetToken(res.debug_reset_token);
      }
      setStep('reset');
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to request password reset.');
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleResetPassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);

    if (!resetToken.trim()) {
      setError('Reset token is required.');
      return;
    }
    if (newPassword.length < 8) {
      setError('New password must be at least 8 characters.');
      return;
    }
    if (newPassword !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    setIsSubmitting(true);
    try {
      const res = await authService.resetPassword({
        token: resetToken.trim(),
        new_password: newPassword,
      });
      showToast({
        type: 'success',
        title: 'Password Updated',
        description: res.message || 'You can now sign in with your new password.',
      });
      navigate('/login', { replace: true });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to reset password.');
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <AuthLayout
      title={step === 'request' ? 'Reset Password' : 'Choose New Password'}
      subtitle={
        step === 'request'
          ? 'Enter your email address to generate a password reset token.'
          : 'Enter your reset token and a new password (8+ characters).'
      }
    >
      <div className="space-y-4">
        {error && (
          <div
            role="alert"
            className="flex items-start gap-2.5 rounded-xl border border-red-800/60 bg-red-950/50 px-3.5 py-3 text-sm text-red-200"
          >
            <AlertCircle className="h-4 w-4 shrink-0 mt-0.5 text-red-400" />
            <span>{error}</span>
          </div>
        )}

        {infoMessage && (
          <div className="flex items-start gap-2.5 rounded-xl border border-[#258BFF]/50 bg-[#050817] px-3.5 py-3 text-sm text-[#F1F5FF]">
            <CheckCircle2 className="h-4 w-4 shrink-0 mt-0.5 text-[#38BFFF]" />
            <span>{infoMessage}</span>
          </div>
        )}

        {step === 'request' ? (
          <form onSubmit={handleRequestReset} noValidate className="space-y-4">
            <Input
              label="Email Address"
              type="email"
              placeholder="you@example.com"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              leftIcon={<Mail className="h-4 w-4" />}
            />

            <Button type="submit" fullWidth size="lg" loading={isSubmitting}>
              Send Reset Token
            </Button>
          </form>
        ) : (
          <form onSubmit={handleResetPassword} noValidate className="space-y-4">
            <Input
              label="Reset Token"
              type="text"
              placeholder="Paste your reset token"
              value={resetToken}
              onChange={(e) => setResetToken(e.target.value)}
              leftIcon={<KeyRound className="h-4 w-4" />}
            />

            <Input
              label="New Password"
              type="password"
              placeholder="At least 8 characters"
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              leftIcon={<Lock className="h-4 w-4" />}
            />

            <Input
              label="Confirm New Password"
              type="password"
              placeholder="Re-enter new password"
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              leftIcon={<Lock className="h-4 w-4" />}
            />

            <Button type="submit" fullWidth size="lg" loading={isSubmitting}>
              Update Password
            </Button>

            <Button
              type="button"
              variant="ghost"
              fullWidth
              onClick={() => {
                setStep('request');
                setError(null);
              }}
            >
              Request another token
            </Button>
          </form>
        )}

        <div className="pt-2 text-center">
          <Link
            to="/login"
            className="inline-flex items-center gap-1.5 text-sm font-semibold text-[#38BFFF] hover:underline"
          >
            <ArrowLeft className="h-4 w-4" />
            <span>Back to Sign In</span>
          </Link>
        </div>
      </div>
    </AuthLayout>
  );
}
