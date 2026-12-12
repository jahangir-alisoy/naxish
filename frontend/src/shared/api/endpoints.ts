import { api } from './client';
import type {
  Achievement,
  AssistantReply,
  Cart,
  CheckIn,
  Category,
  ClientConfig,
  CurrentUser,
  Gift,
  GiftCheckout,
  Home,
  Inbox,
  League,
  LedgerEntry,
  LoyaltySummary,
  LoyaltyTask,
  OfferCard,
  OfferDetail,
  Order,
  OrderSummary,
  Page,
  PartnerDetail,
  PartnerSummary,
  PaymentStart,
  PlusCheckout,
  PlusPlan,
  Preferences,
  PreferencesUpdate,
  PromoPreview,
  Quote,
  Recommendations,
  ReferralInfo,
  SessionInfo,
  SignInResponse,
  SupportTicket,
} from './types';

export interface OfferQuery {
  q?: string;
  category?: string;
  offerType?: string;
  productType?: string;
  partner?: string;
  city?: string;
  minPrice?: string;
  maxPrice?: string;
  eventFrom?: string;
  eventTo?: string;
  plusOnly?: boolean;
  includeSoldOut?: boolean;
  sort?: string;
  page?: number;
  size?: number;
}

function query(params: object): string {
  const search = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '' && value !== false) {
      search.set(key, String(value));
    }
  });
  const text = search.toString();
  return text ? `?${text}` : '';
}

export const catalogApi = {
  config: () => api<ClientConfig>('/config'),
  home: () => api<Home>('/home'),
  earlyAccess: () => api<OfferCard[]>('/early-access'),
  categories: () => api<Category[]>('/categories'),
  partners: () => api<PartnerSummary[]>('/partners'),
  partner: (slug: string) => api<PartnerDetail>(`/partners/${encodeURIComponent(slug)}`),
  offers: (params: OfferQuery) => api<Page<OfferCard>>(`/offers${query(params)}`),
  offer: (slug: string) => api<OfferDetail>(`/offers/${encodeURIComponent(slug)}`),
  recommendations: (placement: string, limit = 12, offerId?: string) =>
    api<Recommendations>(`/recommendations${query({ placement, limit, offerId })}`),
  track: (events: { type: string; offerId?: string; categoryId?: string; query?: string; requestId?: string; placement?: string }[]) =>
    api<void>('/interactions', { method: 'POST', body: { events } }),
};

export const authApi = {
  session: () => api<SessionInfo>('/auth/session'),
  requestCode: (email: string) => api<{ resendAfterSeconds: number }>('/auth/otp/request', { method: 'POST', body: { email } }),
  verify: (email: string, code: string) => api<SignInResponse>('/auth/otp/verify', { method: 'POST', body: { email, code } }),
  register: (body: { email: string; firstName: string; lastName: string; username: string; referralCode?: string }) =>
    api<SignInResponse>('/auth/register', { method: 'POST', body }),
  guest: () => api<SignInResponse>('/auth/guest', { method: 'POST' }),
  completeProfile: (body: { firstName: string; lastName: string; username: string; referralCode?: string }) =>
    api<CurrentUser>('/auth/complete-profile', { method: 'POST', body }),
  usernameAvailability: (username: string) =>
    api<{ username: string; available: boolean }>(`/auth/username-availability${query({ username })}`),
  logout: () => api<void>('/auth/logout', { method: 'POST' }),
};

export const accountApi = {
  me: () => api<CurrentUser>('/me'),
  update: (body: { firstName: string; lastName: string; username: string; phone?: string }) =>
    api<CurrentUser>('/me', { method: 'PATCH', body }),
  preferences: () => api<Preferences>('/me/preferences'),
  updatePreferences: (body: PreferencesUpdate) => api<Preferences>('/me/preferences', { method: 'PUT', body }),
  uploadAvatar: (file: File) => {
    const form = new FormData();
    form.append('file', file);
    return api<CurrentUser>('/me/avatar', { method: 'PUT', body: form });
  },
  removeAvatar: () => api<void>('/me/avatar', { method: 'DELETE' }),
  requestEmailChange: (newEmail: string) => api<{ resendAfterSeconds: number }>('/me/email-change', { method: 'POST', body: { newEmail } }),
  confirmEmailChange: (code: string) => api<CurrentUser>('/me/email-change/confirm', { method: 'POST', body: { code } }),
  resetPersonalization: () => api<void>('/me/personalization-data', { method: 'DELETE' }),
  favorites: () => api<OfferCard[]>('/me/favorites'),
  addFavorite: (offerId: string) => api<void>(`/me/favorites/${offerId}`, { method: 'PUT' }),
  removeFavorite: (offerId: string) => api<void>(`/me/favorites/${offerId}`, { method: 'DELETE' }),
  loyalty: () => api<LoyaltySummary>('/me/loyalty'),
  ledger: (page = 0) => api<Page<LedgerEntry>>(`/me/loyalty/ledger${query({ page, size: 20 })}`),
  tasks: () => api<LoyaltyTask[]>('/me/loyalty/tasks'),
  referral: () => api<ReferralInfo>('/me/referral'),
  plusPlan: () => api<PlusPlan>('/me/plus'),
  plusCheckout: (code?: string) => api<PlusCheckout>('/me/plus/checkout', { method: 'POST', body: { code } }),
  previewCode: (code: string) => api<PromoPreview>('/me/plus/codes/preview', { method: 'POST', body: { code } }),
  redeemCode: (code: string) => api<PlusPlan>('/me/plus/codes/redeem', { method: 'POST', body: { code } }),
  giftCheckout: () => api<GiftCheckout>('/me/plus/gifts/checkout', { method: 'POST' }),
  gifts: () => api<Gift[]>('/me/plus/gifts'),
  checkIn: () => api<CheckIn>('/me/check-in'),
  doCheckIn: () => api<CheckIn>('/me/check-in', { method: 'POST' }),
  league: () => api<League>('/me/league'),
  achievements: () => api<Achievement[]>('/me/achievements'),
  inbox: () => api<Inbox>('/me/notifications'),
  readAll: () => api<void>('/me/notifications/read', { method: 'POST' }),
  read: (id: string) => api<void>(`/me/notifications/${id}/read`, { method: 'POST' }),
  tickets: () => api<SupportTicket[]>('/me/support/tickets'),
};

export const assistantApi = {
  ask: (question: string) => api<AssistantReply>('/assistant/ask', { method: 'POST', body: { question } }),
  suggestions: () => api<string[]>('/assistant/suggestions'),
};

export const commerceApi = {
  cart: () => api<Cart>('/cart'),
  addItem: (offerId: string, quantity: number, recommendationRequestId?: string) =>
    api<Cart>('/cart/items', { method: 'POST', body: { offerId, quantity, recommendationRequestId } }),
  updateItem: (itemId: string, quantity: number) => api<Cart>(`/cart/items/${itemId}`, { method: 'PATCH', body: { quantity } }),
  removeItem: (itemId: string) => api<Cart>(`/cart/items/${itemId}`, { method: 'DELETE' }),
  quote: (pointsToRedeem: number) => api<Quote>('/checkout/quote', { method: 'POST', body: { pointsToRedeem } }),
  checkout: (pointsToRedeem: number, idempotencyKey: string) =>
    api<PaymentStart>('/checkout', { method: 'POST', body: { pointsToRedeem }, headers: { 'Idempotency-Key': idempotencyKey } }),
  pay: (orderId: string) => api<PaymentStart>(`/orders/${orderId}/payment`, { method: 'POST' }),
  confirmStripeSession: (sessionId: string) =>
    api<void>(`/payments/stripe/sessions/${encodeURIComponent(sessionId)}/confirmation`, { method: 'POST' }),
  orders: (page = 0) => api<Page<OrderSummary>>(`/orders${query({ page, size: 20 })}`),
  order: (id: string) => api<Order>(`/orders/${id}`),
  cancel: (id: string) => api<Order>(`/orders/${id}/cancel`, { method: 'POST' }),
  refund: (id: string, orderItemIds?: string[]) => api<Order>(`/orders/${id}/refund`, { method: 'POST', body: { orderItemIds } }),
};

export { query as toQuery };
