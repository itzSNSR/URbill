export type ColorKey = 'mint' | 'blue' | 'lavender' | 'coral' | 'peach' | 'yellow' | 'pink' | 'neutral'
export type PillColor = ColorKey | `#${string}`
export type Visual =
  | { kind: 'emoji'; value: string }
  | { kind: 'image'; src: string; style: 'photo' | 'flat' }
  | { kind: 'none' }
export type Unit =
  | 'pc'
  | 'kg'
  | 'g'
  | 'mg'
  | 'L'
  | 'ml'
  | 'm'
  | 'cm'
  | 'ft'
  | 'dozen'
  | 'pair'
  | 'packet'
  | 'box'
  | 'minute'
  | 'hour'
  | 'day'
  | 'custom'
  | 'open'

export interface PriceRule {
  qty: number
  price: number
}
export interface Product {
  id: string
  name: string
  price: number
  unit: Unit
  customUnit?: string
  visual: Visual
  color: PillColor
  cats: string[]
  mrp?: number
  cost?: number
  rules?: PriceRule[]
  /** Barcodes are strings: leading zeroes preserved, never parsed as numbers. */
  barcodes?: string[]
  /** Archived items stay in old bills but leave the billing catalogue. */
  archived?: boolean
}
export interface Category {
  id: string
  name: string
}
export interface CartLine {
  id: string
  productId: string
  name: string
  visual: Visual
  color: PillColor
  unit: Unit
  customUnit?: string
  qty: number
  rate: number
  rules?: PriceRule[]
  custom: number | null
}
export type PayMethod = 'cash' | 'upi' | 'credit' | 'custom'
export type BillStatus = 'paid' | 'unpaid' | 'partial' | 'pending' | 'cancelled' | 'refunded' | 'failed'
export type ReceiptTemplate = 'modern' | 'minimal' | 'thermal'
export type PaperSize = 'a4' | 'a5' | '58' | '80'
export interface Bill {
  no: string
  date: string
  time: string
  dayOffset: number
  customer?: string
  /** WhatsApp number only. There is no separate phone field. */
  phone?: string
  items: CartLine[]
  discount: number
  total: number
  method: PayMethod
  /** Name of a shop-defined payment method, for example "Credit Card". */
  methodName?: string
  status: BillStatus
  ref?: string
  received?: number
  /** Amount already paid for a credit bill (partial settlement). */
  paid?: number
  /** Archived bills stay in financial statistics. */
  archived?: boolean
  /** Created from sample products while exploring the demo. */
  demo?: boolean
  /** UPI confirmed by the shopkeeper, not by a bank. */
  manualConfirm?: boolean
}

/** One shared definition of every status stamp: label, tone and readable colours. */
export const STATUS_META: Record<BillStatus, { label: string; short: string; tone: string }> = {
  paid: { label: 'PAID', short: 'Paid', tone: 'green' },
  unpaid: { label: 'UNPAID', short: 'Unpaid', tone: 'amber' },
  partial: { label: 'PARTIALLY PAID', short: 'Part paid', tone: 'blue' },
  pending: { label: 'PENDING', short: 'Pending', tone: 'amber' },
  refunded: { label: 'REFUNDED', short: 'Refunded', tone: 'purple' },
  cancelled: { label: 'CANCELLED', short: 'Cancelled', tone: 'grey' },
  failed: { label: 'FAILED', short: 'Failed', tone: 'red' },
}

export const COLOR_KEYS: ColorKey[] = ['mint', 'blue', 'lavender', 'coral', 'peach', 'yellow', 'pink', 'neutral']
export const COLOR_HEX: Record<ColorKey, string> = {
  mint: '#E0EDC9',
  blue: '#D6E8FF',
  lavender: '#E6DFFF',
  coral: '#FFDAD6',
  peach: '#FFE4BF',
  yellow: '#FFF0C2',
  pink: '#FFD8E4',
  neutral: '#FFFFFF',
}

export const WEIGHTED: Unit[] = ['kg', 'g', 'mg', 'L', 'ml', 'm', 'cm', 'ft', 'open']
export const isWeighted = (u: Unit) => WEIGHTED.includes(u)

export const UNIT_LABEL: Record<Unit, string> = {
  pc: 'piece',
  kg: 'kilogram',
  g: 'gram',
  mg: 'milligram',
  L: 'litre',
  ml: 'millilitre',
  m: 'metre',
  cm: 'centimetre',
  ft: 'foot',
  dozen: 'dozen',
  pair: 'pair',
  packet: 'packet',
  box: 'box',
  minute: 'minute',
  hour: 'hour',
  day: 'day',
  custom: 'custom unit',
  open: 'open price',
}

export const unitSuffix = (u: Unit, custom?: string) =>
  u === 'pc' || u === 'open' ? '' : u === 'custom' ? `/${custom ?? 'unit'}` : `/${u}`

const inr0 = new Intl.NumberFormat('en-IN', { maximumFractionDigits: 2, minimumFractionDigits: 0 })
const inr2 = new Intl.NumberFormat('en-IN', { maximumFractionDigits: 2, minimumFractionDigits: 2 })
export const inr = (n: number, exact = false) =>
  `₹${Number.isInteger(Math.round(n * 100) / 100) && !exact ? inr0.format(Math.round(n * 100) / 100) : inr2.format(n)}`

export const fmtQty = (q: number, u: Unit, custom?: string) => {
  const r = (x: number) => Math.round(x * 1000) / 1000
  if (u === 'kg') return q < 1 ? `${r(q * 1000)} g` : `${r(q)} kg`
  if (u === 'L') return q < 1 ? `${r(q * 1000)} ml` : `${r(q)} L`
  if (u === 'pc' || u === 'open') return `× ${r(q)}`
  if (u === 'custom') return `${r(q)} ${custom ?? 'unit'}`
  return `${r(q)} ${u}`
}

export const autoTotal = (qty: number, rate: number, rules?: PriceRule[]) => {
  const hit = rules?.find((r) => Math.abs(r.qty - qty) < 0.0001)
  return hit ? hit.price : Math.round(qty * rate * 100) / 100
}
export const ruleHit = (qty: number, rules?: PriceRule[]) => rules?.find((r) => Math.abs(r.qty - qty) < 0.0001)
export const lineTotal = (l: CartLine) => l.custom ?? autoTotal(l.qty, l.rate, l.rules)
export const cartSubtotal = (c: CartLine[]) => c.reduce((a, l) => a + lineTotal(l), 0)

const img = (src: string, style: 'photo' | 'flat' = 'photo'): Visual => ({ kind: 'image', src, style })
const em = (value: string): Visual => ({ kind: 'emoji', value })

export const SAMPLE_CATEGORIES: Category[] = [
  { id: 'all', name: 'All' },
  { id: 'grocery', name: 'Grocery' },
  { id: 'meat', name: 'Meat' },
  { id: 'veg', name: 'Vegetables' },
  { id: 'drinks', name: 'Drinks' },
  { id: 'bakery', name: 'Bakery' },
]

export const SAMPLE_PRODUCTS: Product[] = [
  {
    id: 'chicken', barcodes: ['2100160000004'],
    name: 'Chicken',
    price: 160,
    unit: 'kg',
    visual: em('🍗'),
    color: 'peach',
    cats: ['meat'],
    cost: 128,
    rules: [
      { qty: 1, price: 160 },
      { qty: 2, price: 300 },
      { qty: 5, price: 720 },
    ],
  },
  { id: 'fish', name: 'Pomfret Fish', price: 180, unit: 'kg', visual: img('/img/fish.webp'), color: 'blue', cats: ['meat'], cost: 140 },
  { id: 'milk', barcodes: ['8901262010016'], name: 'Milk', price: 28, unit: 'pc', visual: em('🥛'), color: 'lavender', cats: ['grocery', 'drinks'], mrp: 30, cost: 25 },
  { id: 'tomato', name: 'Tomato', price: 40, unit: 'kg', visual: img('/img/tomato.webp'), color: 'coral', cats: ['veg'], cost: 28 },
  { id: 'carrot', name: 'Carrot', price: 60, unit: 'kg', visual: em('🥕'), color: 'yellow', cats: ['veg'], cost: 44 },
  { id: 'rice', name: 'Rice', price: 55, unit: 'kg', visual: em('🍚'), color: 'neutral', cats: ['grocery'], cost: 46 },
  { id: 'egg', barcodes: ['8906001200017'], name: 'Egg', price: 7, unit: 'pc', visual: em('🥚'), color: 'yellow', cats: ['grocery'], cost: 5.5 },
  { id: 'bread', barcodes: ['8904004400113'], name: 'Bread', price: 40, unit: 'pc', visual: img('/img/bread.webp'), color: 'peach', cats: ['bakery', 'grocery'], mrp: 45, cost: 32 },
  { id: 'legpiece', name: 'Chicken Leg Piece', price: 220, unit: 'kg', visual: img('/img/chicken-flat.webp', 'flat'), color: 'pink', cats: ['meat'], cost: 180 },
  { id: 'sardine', name: 'മത്തി Sardine', price: 140, unit: 'kg', visual: em('🐟'), color: 'blue', cats: ['meat'], cost: 110 },
  { id: 'onion', name: 'Onion', price: 35, unit: 'kg', visual: em('🧅'), color: 'lavender', cats: ['veg'], cost: 26 },
  { id: 'atta', barcodes: ['8901030700187'], name: 'आटा Atta', price: 48, unit: 'kg', visual: em('🌾'), color: 'mint', cats: ['grocery'], cost: 40 },
  { id: 'oil', barcodes: ['0890123456782'], name: 'Coconut Oil 1 L', price: 210, unit: 'pc', visual: { kind: 'none' }, color: '#BFE3D0', cats: ['grocery'], mrp: 230, cost: 185 },
  { id: 'banana', name: 'Banana', price: 60, unit: 'dozen', visual: em('🍌'), color: 'yellow', cats: ['veg'], cost: 45 },
  { id: 'cola', barcodes: ['8901764012273'], name: 'Cola 750 ml', price: 40, unit: 'pc', visual: em('🥤'), color: 'pink', cats: ['drinks'], mrp: 40, cost: 32 },
  { id: 'tea', barcodes: ['8901725181222'], name: 'Tea Powder 250 g', price: 120, unit: 'packet', visual: em('☕'), color: 'peach', cats: ['grocery', 'drinks'], mrp: 130, cost: 98 },
  { id: 'potato', name: 'Potato', price: 30, unit: 'kg', visual: { kind: 'none' }, color: 'neutral', cats: ['veg'], cost: 22 },
  { id: 'choco', barcodes: ['8901233021232'], name: 'Dark Chocolate', price: 99, unit: 'pc', visual: em('🍫'), color: '#5B3A29', cats: ['bakery'], mrp: 110, cost: 75 },
  { id: 'rusk', barcodes: ['8901063019485'], name: 'Milk Rusk', price: 35, unit: 'packet', visual: em('🥖'), color: 'peach', cats: ['bakery'], cost: 27 },
  { id: 'water', barcodes: ['8906017290019'], name: 'Water 1 L', price: 20, unit: 'pc', visual: em('💧'), color: 'blue', cats: ['drinks'], mrp: 20, cost: 12 },
]

export const lineFrom = (p: Product, qty: number, custom: number | null = null, rate = p.price): CartLine => ({
  id: `${p.id}-${Math.random().toString(36).slice(2, 7)}`,
  productId: p.id,
  name: p.name,
  visual: p.visual,
  color: p.color,
  unit: p.unit,
  customUnit: p.customUnit,
  qty,
  rate,
  rules: p.rules,
  custom,
})

const P = (id: string) => SAMPLE_PRODUCTS.find((p) => p.id === id)!

export const SAMPLE_CART: CartLine[] = [
  { ...lineFrom(P('chicken'), 2, 240), id: 'c1' },
  { ...lineFrom(P('tomato'), 1), id: 'c2' },
  { ...lineFrom(P('milk'), 2), id: 'c3' },
  { ...lineFrom(P('egg'), 6), id: 'c4' },
  { ...lineFrom(P('bread'), 1), id: 'c5' },
]

const mk = (
  no: number,
  dayOffset: number,
  time: string,
  lines: [string, number, number?][],
  method: PayMethod,
  status: BillStatus,
  extra: Partial<Bill> = {},
): Bill => {
  const items = lines.map(([id, q, c], i) => ({ ...lineFrom(P(id), q, c ?? null), id: `b${no}-${i}` }))
  const discount = extra.discount ?? 0
  const dates = ['Today', 'Yesterday', '7 Dec 2025', '6 Dec 2025', '5 Dec 2025', '2 Dec 2025', '28 Nov 2025']
  return {
    no: `MS-${no}`,
    date: dates[dayOffset] ?? `${dayOffset} days ago`,
    time,
    dayOffset,
    items,
    discount,
    total: cartSubtotal(items) - discount,
    method,
    status,
    demo: true,
    ...extra,
  }
}

export const SAMPLE_BILLS: Bill[] = [
  mk(1048, 0, '11:42 AM', [['chicken', 1.5], ['onion', 1], ['tomato', 0.5]], 'upi', 'paid', { customer: 'Anil Kumar', phone: '98470 12345', ref: '534812907766' }),
  mk(1047, 0, '11:05 AM', [['milk', 2], ['bread', 1], ['egg', 12]], 'cash', 'paid', { received: 200 }),
  mk(1046, 0, '10:31 AM', [['rice', 5], ['atta', 5], ['oil', 1], ['tea', 1]], 'credit', 'unpaid', { customer: 'Fathima Stores', phone: '94461 77881' }),
  mk(1045, 0, '9:58 AM', [['fish', 1], ['sardine', 0.5]], 'upi', 'paid', { customer: 'Priya Menon' }),
  mk(1044, 1, '7:12 PM', [['chicken', 2, 300], ['legpiece', 0.5]], 'cash', 'paid', { discount: 10 }),
  mk(1043, 1, '5:40 PM', [['cola', 3], ['water', 2], ['choco', 1]], 'upi', 'refunded', { customer: 'Rahul Nair' }),
  mk(1042, 2, '1:15 PM', [['banana', 1], ['carrot', 1], ['potato', 2]], 'cash', 'paid'),
  mk(1041, 3, '6:22 PM', [['rice', 10], ['oil', 2]], 'credit', 'unpaid', { customer: 'Suresh Hotel', phone: '90370 44210' }),
  mk(1040, 4, '8:05 AM', [['milk', 4], ['rusk', 2]], 'cash', 'cancelled'),
  mk(1039, 5, '12:48 PM', [['chicken', 3], ['egg', 30]], 'upi', 'paid', { customer: 'Hotel Malabar' }),
  mk(1038, 6, '4:10 PM', [['tea', 1], ['rusk', 1]], 'credit', 'partial', { customer: 'Maya Bhavan', phone: '98950 66112', paid: 100 }),
  mk(1037, 8, '10:20 AM', [['chicken', 1], ['onion', 2]], 'cash', 'paid', { archived: true }),
  mk(1036, 12, '6:45 PM', [['milk', 3], ['bread', 2]], 'upi', 'paid', { customer: 'Anu Joseph', phone: '98460 33120', archived: true }),
]

// Analytics sample series
export const MONTHLY = [
  { m: 'Jan', v: 182400 },
  { m: 'Feb', v: 168900 },
  { m: 'Mar', v: 201300 },
  { m: 'Apr', v: 214800 },
  { m: 'May', v: 196200 },
  { m: 'Jun', v: 178500 },
  { m: 'Jul', v: 188700 },
  { m: 'Aug', v: 225600 },
  { m: 'Sep', v: 239100 },
  { m: 'Oct', v: 262400 },
  { m: 'Nov', v: 248300 },
  { m: 'Dec', v: 84650 },
]
export const DAILY = [6120, 7480, 5930, 8210, 9640, 11820, 10350, 7240, 6880, 8920, 9310, 10870, 12460, 11200, 6950, 7710, 8450, 9980, 10120, 13240, 12580, 7360, 8040, 9120, 9870, 11430, 12960, 11780, 8240, 9415]
export const HOURLY = [
  { h: '7a', v: 820 },
  { h: '8a', v: 1460 },
  { h: '9a', v: 1980 },
  { h: '10a', v: 1240 },
  { h: '11a', v: 1690 },
  { h: '12p', v: 720 },
  { h: '4p', v: 540 },
  { h: '5p', v: 960 },
]
export const BEST_PRODUCTS = [
  { id: 'chicken', qty: '186 kg', v: 29760 },
  { id: 'fish', qty: '74 kg', v: 13320 },
  { id: 'milk', qty: '412 pcs', v: 11536 },
  { id: 'rice', qty: '168 kg', v: 9240 },
  { id: 'egg', qty: '1,140 pcs', v: 7980 },
]
export const BEST_CATS = [
  { name: 'Meat', v: 48620, c: 'peach' as ColorKey },
  { name: 'Grocery', v: 22410, c: 'mint' as ColorKey },
  { name: 'Vegetables', v: 8930, c: 'coral' as ColorKey },
  { name: 'Drinks', v: 3470, c: 'blue' as ColorKey },
  { name: 'Bakery', v: 1220, c: 'pink' as ColorKey },
]

export const EMOJI_DB: Record<string, string[]> = {
  chicken: ['🍗', '🐔', '🍖', '🥩', '🐓'],
  fish: ['🐟', '🐠', '🦈', '🍤', '🦐'],
  milk: ['🥛', '🍼', '🐄', '🧈'],
  tomato: ['🍅', '🥫', '🌶️'],
  egg: ['🥚', '🍳', '🐣'],
  bread: ['🍞', '🥖', '🥐', '🥪'],
  rice: ['🍚', '🌾', '🍙', '🍘'],
  apple: ['🍎', '🍏', '🍐'],
  mango: ['🥭', '🍑'],
  tea: ['☕', '🍵', '🫖'],
  onion: ['🧅', '🧄'],
  carrot: ['🥕', '🥬'],
  banana: ['🍌'],
  default: ['🛒', '📦', '🏷️', '🛍️'],
}
export const suggestEmojis = (name: string) => {
  const n = name.toLowerCase()
  const key = Object.keys(EMOJI_DB).find((k) => k !== 'default' && (n.includes(k) || (n.length >= 3 && k.startsWith(n))))
  return EMOJI_DB[key ?? 'default']
}

/** Normalise user/scan input: keep as string, strip whitespace only (leading zeroes are significant). */
export const normBarcode = (raw: string) => raw.replace(/\s+/g, '')
export const findByBarcode = (products: Product[], code: string) => {
  const c = normBarcode(code)
  return c ? products.find((p) => p.barcodes?.includes(c)) : undefined
}
