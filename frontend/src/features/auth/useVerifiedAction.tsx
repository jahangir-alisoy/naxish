import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Sheet } from '../../design-system/components/Sheet';
import { useAuth } from './AuthProvider';
import { EmailVerification } from './EmailVerification';

export function useVerifiedAction() {
  const { t } = useTranslation();
  const { user } = useAuth();
  const [pending, setPending] = useState<(() => void) | null>(null);
  const verified = user?.emailVerified === true;

  useEffect(() => {
    if (verified && pending) {
      setPending(null);
      pending();
    }
  }, [verified, pending]);

  const run = (action: () => void) => {
    if (verified) {
      action();
    } else {
      setPending(() => action);
    }
  };

  const sheet = (
    <Sheet open={pending !== null && !verified} title={t('checkout.verifyTitle')} onClose={() => setPending(null)}>
      <EmailVerification />
    </Sheet>
  );

  return { run, sheet };
}
