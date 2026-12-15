/** Demo users. The ID is sent as the X-User-Id header; the server decides what each one may see. */
export interface DemoUser {
  id: string;
  label: string;
}

export const DEMO_USERS: DemoUser[] = [
  { id: 'brand-user', label: 'Brand user (Amazon, Flipkart)' },
  { id: 'flipkart-user', label: 'Flipkart user' },
  { id: 'myntra-user', label: 'Myntra user' },
];

// The UI lists every demo campaign; the server decides which ones each user may see.
export const DEMO_CAMPAIGNS: string[] = ['amazon-product', 'flipkart-product', 'myntra-product'];
