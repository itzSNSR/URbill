import { createContext, useContext } from 'react'
import {
  SAMPLE_BILLS,
  SAMPLE_CART,
  SAMPLE_CATEGORIES,
  SAMPLE_PRODUCTS,
  cartSubtotal,
  lineFrom,
  type Bill,
  type BillStatus,
  type CartLine,
  type Category,
  type PaperSize,
  type PayMethod,
  type Product,
  type ReceiptTemplate,
  type Visual,
} from './data'

export type Tab = 'billing' | 'items' | 'history' | 'sales'
export interface Overlay {
  type: string
  p?: any
}
export type Accent = 'green' | 'teal' | 'indigo' | 'plum' | 'terracotta'
export const ACCENTS: Record<Accent, { light: string; dark: string; soft: string; softDark: string; name: string }> = {
  green: { light: '#246B50', dark: '#8BD5B0', soft: '#D4EAD9', softDark: '#1D4C39', name: 'Leaf green' },
  teal: { light: '#00696E', dark: '#80D4D9', soft: '#CDEDEE', softDark: '#124B4E', name: 'Lagoon teal' },
  indigo: { light: '#4355B9', dark: '#BAC3FF', soft: '#DEE0FF', softDark: '#2B3A8A', name: 'Indigo' },
  plum: { light: '#8E4585', dark: '#FFAAF0', soft: '#FFD7F3', softDark: '#5E2557', name: 'Plum' },
  terracotta: { light: '#9C4A23', dark: '#FFB693', soft: '#FFDBCC', softDark: '#6B2F12', name: 'Terracotta' },
}

export interface Store {
  name: string
  appName: string
  customAppName: boolean
  address: string
  phone: string
  gstin: string
  logo: Visual | null
  upiId: string
  upiName: string
}

export interface BarcodePrefs {
  enabled: boolean
  continuous: boolean
  sound: boolean
  vibrate: boolean
}
export interface LastScan {
  productId: string
  code: string
  added: number
  inCart: number
  at: number
}

export type UpdateState = 'idle' | 'checking' | 'latest' | 'available' | 'downloading' | 'ready' | 'failed' | 'offline' | 'invalid'
export type BackupState = 'idle' | 'progress' | 'done' | 'failed' | 'invalid'

export interface AppState {
  theme: 'light' | 'dark' | 'system' | 'amoled'
  accent: Accent
  /** Billing layout. List is the default and the choice is remembered. */
  layout: 'list' | 'grid'
  /** Tutorials that the owner has already finished. */
  tutorialsSeen: string[]
  /** Id of the tutorial that is showing now, if any. */
  tutorial: string | null
  /** Announcement ids acknowledged with Got it. */
  announcementsRead: string[]
  /** Announcements the owner removed with the X button. */
  announcementsCleared: string[]
  /** True while the owner explores with the sample catalogue. */
  sampleMode: boolean
  /** Keep sample products when starting real billing. */
  keepSamples: boolean
  showSignature: boolean
  signaturePaidOnly: boolean
  signature: Visual | null
  receiptTemplate: ReceiptTemplate
  paper: PaperSize
  showReceiptFooter: boolean
  store: Store
  products: Product[]
  categories: Category[]
  defaultCat: string
  activeCat: string
  cart: CartLine[]
  discount: { kind: 'flat' | 'pct'; value: number } | null
  /** Only two optional fields: name and WhatsApp number. */
  customer: { name: string; phone: string; wa: string; sameWa: boolean }
  payMethod: PayMethod
  cashReceived: string
  /** Amount the customer pays now on a credit bill. */
  creditPaid: string
  /** Shop-defined payment names (Credit Card, Bank transfer and so on). */
  customPayMethods: string[]
  /** Name typed in the custom payment panel. */
  customPayName: string
  bills: Bill[]
  lastBill: string | null
  tab: Tab
  stack: Overlay[]
  sheet: Overlay | null
  dialog: Overlay | null
  snack: { msg: string; id: number; action?: string; undo?: () => void } | null
  search: string
  searchOpen: boolean
  histFilter: string
  histSort: 'new' | 'old' | 'high' | 'low'
  salesRange: 'day' | 'yesterday' | 'week' | 'month' | 'year' | 'custom'
  qrVisible: boolean
  printer: { connected: boolean; name: string; paper: '58' | '80' }
  online: boolean
  update: UpdateState
  updateProgress: number
  backup: BackupState
  backupProgress: number
  lastBackup: string
  language: 'en' | 'ml' | 'hi'
  receiptFormat: 'digital' | 'pdf' | '58' | '80'
  billPrefix: string
  thanks: string
  taxOn: boolean
  taxName: string
  taxRate: number
  /** Optional second tax, for countries or shops that charge two taxes. */
  tax2On: boolean
  tax2Name: string
  tax2Rate: number
  /** Show the tax registration number (GSTIN / VATIN / TIN) on receipts. */
  showTaxId: boolean
  taxIdLabel: string
  showLogo: boolean
  methods: Record<PayMethod, boolean>
  imagesState: 'ok' | 'loading' | 'offline' | 'unavailable'
  /** Persisted preference (DataStore in the native app). Default OFF. */
  barcode: BarcodePrefs
  /** Camera permission is only requested when a scanner is opened. */
  camPerm: 'unknown' | 'granted' | 'denied'
  camError: boolean
  lastScan: LastScan | null
}

export const baseState = (): AppState => ({
  /** Fresh installations start in dark mode. Android can follow the system later. */
  theme: 'dark',
  accent: 'green',
  layout: 'list',
  tutorialsSeen: [],
  tutorial: null,
  announcementsRead: [],
  announcementsCleared: [],
  sampleMode: true,
  keepSamples: true,
  showSignature: false,
  signaturePaidOnly: true,
  signature: null,
  receiptTemplate: 'modern',
  paper: 'a4',
  showReceiptFooter: true,
  store: {
    name: 'My Store',
    appName: 'My Store Bill',
    customAppName: false,
    address: 'Near Bus Stand, MG Road, Thrissur, Kerala 680001',
    phone: '+91 98470 55210',
    gstin: '32ABCDE1234F1Z5',
    logo: null,
    upiId: 'mystore@okaxis',
    upiName: 'My Store',
  },
  products: SAMPLE_PRODUCTS,
  categories: SAMPLE_CATEGORIES,
  defaultCat: 'all',
  activeCat: 'all',
  cart: [],
  discount: null,
  customer: { name: '', phone: '', wa: '', sameWa: true },
  payMethod: 'cash',
  cashReceived: '',
  creditPaid: '',
  customPayMethods: [],
  customPayName: '',
  bills: SAMPLE_BILLS,
  lastBill: null,
  tab: 'billing',
  stack: [],
  sheet: null,
  dialog: null,
  snack: null,
  search: '',
  searchOpen: false,
  histFilter: 'all',
  histSort: 'new',
  salesRange: 'month',
  qrVisible: false,
  printer: { connected: true, name: 'RPP02N · 58 mm', paper: '58' },
  online: true,
  update: 'idle',
  updateProgress: 0,
  backup: 'idle',
  backupProgress: 0,
  lastBackup: 'Today, 9:02 AM · Local storage',
  language: 'en',
  receiptFormat: 'digital',
  billPrefix: 'MS-',
  thanks: 'Thank you! Visit again.',
  taxOn: false,
  taxName: 'GST',
  taxRate: 5,
  tax2On: false,
  tax2Name: 'Sales Tax',
  tax2Rate: 2,
  showTaxId: false,
  taxIdLabel: 'GSTIN',
  showLogo: true,
  methods: { cash: true, upi: true, credit: true, custom: true },
  imagesState: 'ok',
  barcode: { enabled: false, continuous: true, sound: true, vibrate: true },
  camPerm: 'unknown',
  camError: false,
  lastScan: null,
})

export const withBarcode = (s: AppState, on = true): AppState => ({ ...s, barcode: { ...s.barcode, enabled: on } })

export const withCart = (s: AppState): AppState => ({ ...s, cart: SAMPLE_CART })

type Setter = (fn: (s: AppState) => AppState) => void
interface Ctx {
  s: AppState
  set: Setter
  interactive: boolean
}
export const AppCtx = createContext<Ctx>(null as unknown as Ctx)

export const discountAmount = (s: AppState) => {
  const sub = cartSubtotal(s.cart)
  if (!s.discount) return 0
  return s.discount.kind === 'flat' ? Math.min(s.discount.value, sub) : Math.round(sub * s.discount.value) / 100
}
export type TaxPart = { key: 'tax1' | 'tax2'; name: string; rate: number; amount: number }

/** Tax lines for a taxable base (after discount). Both taxes are optional. */
export const taxPartsFor = (s: AppState, base: number): TaxPart[] => {
  const parts: TaxPart[] = []
  const safeBase = Math.max(0, base)
  if (s.taxOn) {
    parts.push({ key: 'tax1', name: s.taxName.trim() || 'Tax', rate: s.taxRate, amount: Math.round(safeBase * s.taxRate) / 100 })
  }
  if (s.tax2On) {
    parts.push({ key: 'tax2', name: s.tax2Name.trim() || 'Second tax', rate: s.tax2Rate, amount: Math.round(safeBase * s.tax2Rate) / 100 })
  }
  return parts
}

export const taxParts = (s: AppState) => taxPartsFor(s, cartSubtotal(s.cart) - discountAmount(s))
export const taxAmount = (s: AppState) =>
  Math.round(taxParts(s).reduce((sum, t) => sum + t.amount, 0) * 100) / 100
export const hasTax = (s: AppState) => s.taxOn || s.tax2On
export const taxIdText = (s: AppState) =>
  s.showTaxId && s.store.gstin ? `${s.taxIdLabel.trim() || 'Tax No.'} ${s.store.gstin}` : ''
export const grandTotal = (s: AppState) => Math.round((cartSubtotal(s.cart) - discountAmount(s) + taxAmount(s)) * 100) / 100

let snackId = 1

export function useApp() {
  const { s, set, interactive } = useContext(AppCtx)
  const nav = {
    push: (type: string, p?: any) =>
      set((s) => ({ ...s, stack: [...s.stack, { type, p }], sheet: null, dialog: null, searchOpen: false })),
    replace: (type: string, p?: any) =>
      set((s) => ({ ...s, stack: [...s.stack.slice(0, -1), { type, p }], sheet: null, dialog: null })),
    pop: () => set((s) => ({ ...s, stack: s.stack.slice(0, -1), sheet: null, dialog: null })),
    root: (tab?: Tab) =>
      set((s) => ({ ...s, stack: [], sheet: null, dialog: null, tab: tab ?? s.tab, searchOpen: false })),
    tab: (tab: Tab) => set((s) => ({ ...s, tab, stack: [], sheet: null, dialog: null, searchOpen: false })),
    /** Settings lives in the stack (opened from the top-bar gear), so Back returns to wherever it was opened from. */
    openSettings: (sub?: string) =>
      set((s) => ({
        ...s,
        stack: [...s.stack, { type: 'settings' }, ...(sub ? [{ type: sub }] : [])],
        sheet: null,
        dialog: null,
        searchOpen: false,
      })),
    openScanner: (mode: 'bill' | 'assign' = 'bill') =>
      set((s) => ({ ...s, stack: [...s.stack, { type: 'scanner', p: { mode } }], sheet: null, dialog: null, searchOpen: false })),
    sheet: (type: string, p?: any) => set((s) => ({ ...s, sheet: { type, p }, dialog: null })),
    closeSheet: () => set((s) => ({ ...s, sheet: null })),
    dialog: (type: string, p?: any) => set((s) => ({ ...s, dialog: { type, p } })),
    closeDialog: () => set((s) => ({ ...s, dialog: null })),
    toast: (msg: string, action?: string, undo?: () => void) =>
      set((s) => ({ ...s, snack: { msg, id: snackId++, action, undo } })),
    back: () =>
      set((s) =>
        s.dialog
          ? { ...s, dialog: null }
          : s.sheet
            ? { ...s, sheet: null }
            : s.searchOpen
              ? { ...s, searchOpen: false, search: '' }
              : s.stack.length
                ? { ...s, stack: s.stack.slice(0, -1) }
                : s.tab !== 'billing'
                  ? { ...s, tab: 'billing' }
                  : s,
      ),
  }

  const act = {
    addToCart: (p: Product, qty = 1, custom: number | null = null, rate = p.price) =>
      set((s) => {
        const existing = s.cart.find((l) => l.productId === p.id && l.custom === null && custom === null && l.rate === rate)
        if (existing && p.unit !== 'kg' && p.unit !== 'L')
          return { ...s, cart: s.cart.map((l) => (l === existing ? { ...l, qty: l.qty + qty } : l)) }
        return { ...s, cart: [...s.cart, lineFrom(p, qty, custom, rate)] }
      }),
    updateLine: (id: string, patch: Partial<CartLine>) =>
      set((s) => ({ ...s, cart: s.cart.map((l) => (l.id === id ? { ...l, ...patch } : l)) })),
    removeLine: (id: string) => set((s) => ({ ...s, cart: s.cart.filter((l) => l.id !== id) })),
    /** Reduce a line; at zero the line leaves the cart and Undo puts it back. */
    stepLine: (id: string, delta: number) =>
      set((s) => {
        const line = s.cart.find((l) => l.id === id)
        if (!line) return s
        const q = Math.round((line.qty + delta) * 1000) / 1000
        if (q <= 0)
          return {
            ...s,
            cart: s.cart.filter((l) => l.id !== id),
            snack: {
              msg: `${line.name} removed from the bill`,
              id: snackId++,
              action: 'Undo',
              undo: () => set((x) => ({ ...x, cart: [line, ...x.cart], snack: null })),
            },
          }
        return { ...s, cart: s.cart.map((l) => (l.id === id ? { ...l, qty: q } : l)) }
      }),
    complete: (method: PayMethod, status: BillStatus, ref?: string, manualConfirm?: boolean, methodName?: string) =>
      set((s) => {
        const customName = method === 'custom' ? methodName?.trim().slice(0, 30) || 'Other payment' : undefined
        const last = Math.max(...s.bills.map((b) => Number(b.no.replace(/\D/g, '')) || 0), 1048)
        const now = new Date()
        const creditPaid = method === 'credit' ? Math.max(0, Number(s.creditPaid) || 0) : 0
        const effective: BillStatus =
          method === 'credit' && creditPaid > 0 ? (creditPaid >= grandTotal(s) ? 'paid' : 'partial') : status
        const bill: Bill = {
          no: `${s.billPrefix}${last + 1}`,
          date: 'Today',
          time: now.toLocaleTimeString('en-IN', { hour: 'numeric', minute: '2-digit' }).toUpperCase(),
          dayOffset: 0,
          customer: s.customer.name || undefined,
          phone: s.customer.phone || undefined,
          items: s.cart,
          discount: discountAmount(s),
          total: grandTotal(s),
          method,
          methodName: customName,
          status: effective,
          ref,
          received: method === 'cash' ? (s.cashReceived ? Number(s.cashReceived) : undefined) : creditPaid || undefined,
          paid: method === 'credit' && creditPaid > 0 ? creditPaid : undefined,
          manualConfirm,
          demo: s.sampleMode,
        }
        return {
          ...s,
          bills: [bill, ...s.bills],
          customPayMethods:
            customName && !s.customPayMethods.some((m) => m.toLowerCase() === customName.toLowerCase())
              ? [...s.customPayMethods, customName]
              : s.customPayMethods,
          lastBill: bill.no,
          stack: [{ type: 'complete', p: { no: bill.no } }],
          sheet: null,
          dialog: null,
          qrVisible: false,
        }
      }),
    newBill: () =>
      set((s) => ({
        ...s,
        cart: [],
        discount: null,
        customer: { name: '', phone: '', wa: '', sameWa: true },
        cashReceived: '',
        creditPaid: '',
        customPayName: '',
        payMethod: 'cash',
        stack: [],
        tab: 'billing',
        sheet: null,
        dialog: null,
      })),
    saveProduct: (p: Product) =>
      set((s) => {
        const exists = s.products.some((x) => x.id === p.id)
        return { ...s, products: exists ? s.products.map((x) => (x.id === p.id ? p : x)) : [p, ...s.products] }
      }),
  }
  return { s, set, nav, act, interactive }
}
