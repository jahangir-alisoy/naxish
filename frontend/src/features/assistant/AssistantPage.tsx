import { useEffect, useRef, useState, type FormEvent } from 'react';
import { Link, useSearchParams } from 'react-router';
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { ArrowRight, ArrowUp, LifeBuoy } from '../../design-system/icons';
import { assistantApi } from '../../shared/api/endpoints';
import type { AssistantReply } from '../../shared/api/types';
import { errorMessage } from '../../design-system/components/States';
import { useAuth } from '../auth/AuthProvider';
import { AiMark } from './AiMark';

interface Message {
  id: number;
  from: 'me' | 'bot';
  text: string;
  greeting?: boolean;
  link?: string;
  related?: string[];
  ticket?: number;
  signIn?: boolean;
}

const LINK_LABELS: Record<string, string> = {
  '/plus': 'plus.title',
  '/rewards': 'nav.loyalty',
  '/league': 'nav.league',
  '/referral': 'referral.short',
  '/orders': 'nav.orders',
  '/cart': 'nav.cart',
  '/ai': 'forYou.title',
  '/account': 'nav.account',
  '/account/settings': 'nav.settings',
  '/': 'nav.home',
};

const MIN_THINKING_MS = 700;

let sequence = 0;

function nextId(): number {
  sequence += 1;
  return sequence;
}

export default function AssistantPage() {
  const { t } = useTranslation();
  const { user } = useAuth();
  const [params, setParams] = useSearchParams();
  const suggestions = useQuery({ queryKey: ['assistant', 'suggestions'], queryFn: assistantApi.suggestions, staleTime: 5 * 60_000 });
  const [messages, setMessages] = useState<Message[]>(() => [{ id: nextId(), from: 'bot', text: '', greeting: true }]);
  const [input, setInput] = useState('');
  const [thinking, setThinking] = useState(false);
  const end = useRef<HTMLDivElement>(null);
  const field = useRef<HTMLInputElement>(null);
  const asked = useRef(false);

  const toMessage = (reply: AssistantReply): Message => {
    if (reply.answered && reply.answer) {
      return { id: nextId(), from: 'bot', text: reply.answer, link: reply.link, related: reply.related };
    }
    if (reply.ticketNumber) {
      return { id: nextId(), from: 'bot', text: t('assistant.ticket', { number: reply.ticketNumber }), ticket: reply.ticketNumber, related: reply.related };
    }
    if (reply.signInRequired) {
      return { id: nextId(), from: 'bot', text: t('assistant.signIn'), signIn: true, related: reply.related };
    }
    return { id: nextId(), from: 'bot', text: t('assistant.unknown'), related: reply.related };
  };

  const ask = async (question: string) => {
    const text = question.trim();
    if (!text || thinking) {
      return;
    }
    setMessages((current) => [...current, { id: nextId(), from: 'me', text }]);
    setInput('');
    setThinking(true);
    const started = Date.now();
    let message: Message;
    try {
      message = toMessage(await assistantApi.ask(text));
    } catch (failure) {
      message = { id: nextId(), from: 'bot', text: errorMessage(failure, t('errors.generic')) };
    }
    await new Promise((resolve) => window.setTimeout(resolve, Math.max(0, MIN_THINKING_MS - (Date.now() - started))));
    setMessages((current) => [...current, message]);
    setThinking(false);
  };

  useEffect(() => {
    const question = params.get('q');
    if (question && !asked.current) {
      asked.current = true;
      setParams({}, { replace: true });
      void ask(question);
    }
  }, [params]);

  useEffect(() => {
    end.current?.scrollIntoView({ behavior: 'smooth', block: 'end' });
  }, [messages, thinking]);

  const submit = (event: FormEvent) => {
    event.preventDefault();
    void ask(input);
    field.current?.focus();
  };

  const fresh = messages.length === 1;
  const last = messages[messages.length - 1];
  return (
    <div className="container page chat-page">
      <header className="chat-head">
        <AiMark size={40} thinking={thinking} />
        <div className="chat-head-copy">
          <h1 className="chat-title">{t('assistant.name')}</h1>
          <span className="chat-status">
            <span className="chat-dot" aria-hidden="true" />
            {thinking ? t('assistant.thinking') : t('assistant.online')}
          </span>
        </div>
      </header>
      <ol className="chat-log" aria-live="polite">
        {messages.map((message) => (
          <li key={message.id} className={`msg-row msg-row-${message.from}`}>
            {message.from === 'bot' && <AiMark size={28} />}
            <div className={`msg msg-${message.from}`}>
              <p>{message.greeting ? t('assistant.greeting') : message.text}</p>
              {message.ticket && (
                <span className="msg-ticket">
                  <LifeBuoy size={14} aria-hidden="true" />#{message.ticket}
                </span>
              )}
              {message.link && (
                <Link to={message.link} className="msg-link">
                  {t(LINK_LABELS[message.link] ?? 'assistant.open')}
                  <ArrowRight size={15} aria-hidden="true" />
                </Link>
              )}
              {message.signIn && !user && (
                <Link to="/auth?returnTo=%2Fai%2Fchat" className="msg-link">
                  {t('common.signIn')}
                  <ArrowRight size={15} aria-hidden="true" />
                </Link>
              )}
            </div>
          </li>
        ))}
        {thinking && (
          <li className="msg-row msg-row-bot">
            <AiMark size={28} thinking />
            <div className="msg msg-bot typing" aria-label={t('assistant.thinking')}>
              <span />
              <span />
              <span />
            </div>
          </li>
        )}
      </ol>
      {!thinking && (fresh ? suggestions.data : last.related)?.length ? (
        <div className="chat-chips">
          {(fresh ? (suggestions.data ?? []) : (last.related ?? [])).slice(0, 4).map((question) => (
            <button key={question} type="button" className="chip" onClick={() => void ask(question)}>
              {question}
            </button>
          ))}
        </div>
      ) : null}
      <div ref={end} className="chat-end" />
      <form className="chat-composer glass" onSubmit={submit}>
        <input
          ref={field}
          className="chat-input"
          value={input}
          onChange={(event) => setInput(event.target.value)}
          placeholder={t('assistant.placeholder')}
          aria-label={t('assistant.placeholder')}
          maxLength={300}
          enterKeyHint="send"
          autoComplete="off"
        />
        <button type="submit" className="chat-send" disabled={!input.trim() || thinking} aria-label={t('assistant.send')}>
          <ArrowUp size={20} aria-hidden="true" />
        </button>
      </form>
    </div>
  );
}
