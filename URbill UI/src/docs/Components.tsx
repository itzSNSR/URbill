import { useState, type ReactNode } from "react";
import {
  ArrowRight,
  Check,
  CircleCheck,
  MoreVertical,
  Package,
  Plus,
  Search,
  Settings,
  Trash2,
  WifiOff,
} from "lucide-react";
import { SAMPLE_BILLS, SAMPLE_PRODUCTS, DAILY, MONTHLY } from "../proto/data";
import { baseState, type Tab } from "../proto/state";
import {
  BottomNav,
  Btn,
  CatPill,
  Checkbox,
  Chip,
  Choice,
  Dialog,
  EmptyState,
  Field,
  IconBtn,
  Note,
  ProductPill,
  Progress,
  QtyStepper,
  Radio,
  ScanButton,
  SearchField,
  Sheet,
  Snackbar,
  Spinner,
  StoreLogo,
  Toggle,
  TopBar,
  cx,
} from "../proto/ui";
import { Receipt, DemoQR } from "../proto/screens/Checkout";
import { BarChart, PaymentSplit, TrendChart } from "../proto/screens/Sales";
import { Label, Spec, Stage } from "./Stage";

const P = (id: string) => SAMPLE_PRODUCTS.find((p) => p.id === id)!;

function Both({
  children,
  cols = 1,
  pad = "p-5",
}: {
  children: (dark: boolean) => ReactNode;
  cols?: number;
  pad?: string;
}) {
  return (
    <div className={cx("grid gap-3", cols === 2 ? "lg:grid-cols-2" : "")}>
      {[false, true].map((d) => (
        <Stage key={String(d)} dark={d} className={cx("rounded-[24px]", pad)}>
          <p className="mb-3 font-mono text-[10.5px] font-semibold tracking-wide text-ink-3 uppercase">
            {d ? "Dark" : "Light"}
          </p>
          {children(d)}
        </Stage>
      ))}
    </div>
  );
}

export default function Components() {
  const [tog, setTog] = useState(true);
  const [nav, setNav] = useState<Tab>("billing");
  return (
    <div className="space-y-6">
      <Spec
        title="Buttons"
        sub="Pill-shaped. Heights 36 / 48 / 56 dp. Primary for the single main action per screen; destructive variants never sit beside billing actions."
      >
        <Both cols={2}>
          {() => (
            <div className="space-y-4">
              <div className="flex flex-wrap items-center gap-2">
                <Btn>Primary</Btn>
                <Btn variant="tonal">Tonal</Btn>
                <Btn variant="outline">Outline</Btn>
                <Btn variant="text">Text</Btn>
              </div>
              <div className="flex flex-wrap items-center gap-2">
                <Btn size="lg" icon={Plus}>
                  Large + icon
                </Btn>
                <Btn size="sm" trailing={ArrowRight}>
                  Small
                </Btn>
                <Btn disabled>Disabled</Btn>
              </div>
              <div className="flex flex-wrap items-center gap-2">
                <Btn variant="danger" icon={Trash2}>
                  Danger
                </Btn>
                <Btn variant="dangerTonal">Danger tonal</Btn>
                <IconBtn icon={Plus} label="Add" tone="primary" size={48} />
                <IconBtn icon={Search} label="Search" tone="soft" size={48} />
                <IconBtn icon={Trash2} label="Delete" tone="danger" size={48} />
              </div>
            </div>
          )}
        </Both>
      </Spec>

      <Spec
        title="Floating app bar & bottom navigation"
        sub="App bar: 56 dp pill, 12 dp side inset, below the status-bar inset. Billing bar trailing actions: Settings gear and overflow (44 dp each). Bottom nav: 64 dp capsule, 16 dp inset. Barcode OFF has four equally weighted, labelled destinations with an active pill indicator. Barcode ON has equal left and right regions around a 76 dp centre slot, with Billing and Items on the left and History and Statistics on the right. The 64 dp scanner rises 22 dp, so the bill bar and FABs move up by the same amount."
      >
        <Both cols={2} pad="py-5">
          {() => (
            <div className="space-y-3">
              <TopBar
                lead={
                  <span className="pl-0.5">
                    <StoreLogo v={null} size={42} />
                  </span>
                }
                title="My Store"
                sub="New bill · MS-1049"
                actions={
                  <span className="flex">
                    <IconBtn icon={Settings} label="Settings" size={44} />
                    <IconBtn icon={MoreVertical} label="More" size={44} />
                  </span>
                }
              />
              <TopBar
                title="Edit product"
                sub="Chicken"
                onBack={() => {}}
                actions={<IconBtn icon={Trash2} label="Delete" size={44} className="text-danger" />}
              />
              <TopBar
                title="Items"
                sub="20 products · 5 categories"
                actions={<IconBtn icon={Plus} label="Add" tone="primary" size={44} />}
              />
              <Label>Barcode OFF · 4 destinations</Label>
              <div>
                <BottomNav active={nav} onChange={setNav} />
              </div>
              <div className="pt-1">
                <Label>Barcode ON · centred scanner</Label>
              </div>
              <div className="relative pt-6">
                <span
                  className="pointer-events-none absolute top-0 bottom-0 left-1/2 w-px bg-danger/40"
                  aria-hidden
                />
                <BottomNav active={nav} onChange={setNav} barcode />
              </div>
              <div className="mx-4 flex h-14 items-center gap-3 rounded-full bg-primary pr-2 pl-2 text-on-primary shadow-e3">
                <span className="grid h-10 w-10 place-items-center rounded-full bg-on-primary/15 font-bold">
                  5
                </span>
                <span className="flex-1 leading-tight">
                  <span className="block text-[11px] opacity-80">5 items · Current bill</span>
                  <span className="tnum block text-[17px] font-bold">₹482</span>
                </span>
                <span className="flex h-10 items-center gap-1.5 rounded-full bg-on-primary px-4 text-[14px] font-bold text-primary">
                  View Bill <ArrowRight size={17} />
                </span>
              </div>
            </div>
          )}
        </Both>
      </Spec>

      <Spec
        title="Product pills · variants"
        sub="Property: visual = emoji | photo | flat 2D | none; colour = pastel | neutral | custom HEX; state = default | in-bill badge | selected. The colour fills the entire pill and is identical in All and every category."
      >
        <Both cols={2}>
          {() => (
            <div className="grid grid-cols-2 gap-2.5">
              <div>
                <Label>Emoji · pastel</Label>
                <ProductPill p={P("chicken")} />
              </div>
              <div>
                <Label>Real photo</Label>
                <ProductPill p={P("fish")} />
              </div>
              <div>
                <Label>Flat 2D image</Label>
                <ProductPill p={P("legpiece")} />
              </div>
              <div>
                <Label>Text only · custom</Label>
                <ProductPill p={P("oil")} />
              </div>
              <div>
                <Label>Default neutral</Label>
                <ProductPill p={P("potato")} />
              </div>
              <div>
                <Label>Dark custom HEX</Label>
                <ProductPill p={P("choco")} />
              </div>
              <div>
                <Label>In bill · badge</Label>
                <ProductPill p={P("milk")} badge="×2" />
              </div>
              <div>
                <Label>Malayalam name</Label>
                <ProductPill p={P("sardine")} badge="500 g" />
              </div>
            </div>
          )}
        </Both>
      </Spec>

      <Spec
        title="Scanner button & History search row"
        sub="Scanner: 64 dp circle, primary fill, 5 dp ring in the background colour (reads as a notch), soft accent glow, scale 0.92 on press. History search stays full width in both modes; Statistics is always in the bottom navigation."
      >
        <Both cols={2}>
          {() => (
            <div className="space-y-4">
              <div className="flex items-center gap-6 pl-2">
                <ScanButton />
                <ScanButton size={56} />
                <span className="text-[12px] text-ink-3">64 dp default · 56 dp compact</span>
              </div>
              <div>
                <Label>Barcode OFF · full width</Label>
                <SearchField value="" placeholder="Bill number or customer" />
              </div>
              <div>
                <Label>Barcode ON · full width</Label>
                <SearchField value="" placeholder="Bill number or customer" />
              </div>
            </div>
          )}
        </Both>
      </Spec>

      <Spec
        title="Category pills, search & chips"
        sub="Category pill states: default, active, default-category star, add (dashed). Long-press opens the category menu."
      >
        <Both cols={2}>
          {() => (
            <div className="space-y-3">
              <div className="flex flex-wrap gap-2">
                <CatPill label="All" />
                <CatPill label="Meat" active isDefault />
                <CatPill label="Grocery" />
                <CatPill label="Vegetables" isDefault />
                <CatPill icon={Plus} dashed />
              </div>
              <SearchField value="" placeholder="Search 20 products" />
              <SearchField value="chicken" onChange={() => {}} />
              <div className="flex flex-wrap gap-2">
                <Choice active>1 kg</Choice>
                <Choice>1.5 kg</Choice>
                <Chip tone="green">Paid</Chip>
                <Chip tone="amber">Unpaid</Chip>
                <Chip tone="red">Refunded</Chip>
                <Chip tone="blue">UPI</Chip>
                <Chip>Cancelled</Chip>
              </div>
            </div>
          )}
        </Both>
      </Spec>

      <Spec
        title="Inputs & selection controls"
        sub="Fields: 52 dp, 18 dp radius, label above, helper or error below (errors never rely on colour alone; they always have text). Currency fields use a ₹ prefix and tabular digits."
      >
        <Both cols={2}>
          {() => (
            <div className="space-y-3">
              <Field label="Product name" value="Chicken" />
              <Field label="Store address" optional value="" placeholder="Shop no., street, town" />
              <Field
                label="Selling price"
                prefix="₹"
                value=""
                placeholder="0"
                error="Enter a valid selling price, like 40 or 12.50"
              />
              <Field label="Final selling price" prefix="₹" big value="240" />
              <div className="flex flex-wrap items-center gap-5">
                <Toggle on={tog} onChange={setTog} />
                <Toggle on={false} />
                <Checkbox on label="Save as default rate" />
                <Checkbox on={false} label="Unchecked" />
              </div>
              <div className="flex items-center gap-4">
                <div className="w-40">
                  <Radio on label="58 mm" />
                </div>
                <div className="w-40">
                  <Radio on={false} label="80 mm" />
                </div>
              </div>
              <div className="flex flex-wrap gap-3">
                <QtyStepper value="1.5 kg" />
                <QtyStepper value="×3" small />
              </div>
            </div>
          )}
        </Both>
      </Spec>

      <Spec
        title="Bottom sheet, dialog & snackbar"
        sub="Sheets: 32 dp top radius, drag handle, sticky footer action above the gesture inset; content scrolls and the footer rises with the keyboard (imePadding). Dialogs are reserved for confirmations."
      >
        <div className="grid gap-4 lg:grid-cols-3">
          <Stage className="relative h-[460px] overflow-hidden rounded-[28px] ring-1 ring-black/5">
            <div className="absolute inset-0 bg-bg" />
            <Sheet
              title="Discount"
              sub="Subtotal ₹502"
              onClose={() => {}}
              footer={
                <Btn size="lg" full>
                  Apply · new total ₹482
                </Btn>
              }
            >
              <Field big prefix="₹" value="20" />
              <div className="mt-3 flex gap-2">
                <Choice>₹10</Choice>
                <Choice active>₹20</Choice>
                <Choice>₹50</Choice>
              </div>
            </Sheet>
          </Stage>
          <Stage className="relative h-[460px] overflow-hidden rounded-[28px] ring-1 ring-black/5">
            <div className="absolute inset-0 bg-bg" />
            <Dialog
              icon={Trash2}
              tone="danger"
              title="Delete “Meat”?"
              onClose={() => {}}
              actions={
                <>
                  <Btn variant="text">Cancel</Btn>
                  <Btn variant="danger">Delete category</Btn>
                </>
              }
            >
              Only the category is removed. Its 4 products stay in All.
            </Dialog>
          </Stage>
          <Stage dark className="flex h-[460px] flex-col justify-end gap-3 rounded-[28px] p-4">
            <Snackbar msg="Chicken added · now in All" />
            <Snackbar msg="Bill cancelled · record kept" action="Undo" />
            <Note tone="amber" icon={WifiOff}>
              <b>You're offline.</b> Emoji suggestions still work.
            </Note>
            <Note icon={CircleCheck} tone="green">
              Backup complete · Just now
            </Note>
          </Stage>
        </div>
      </Spec>

      <Spec
        title="Empty, loading & error states"
        sub="Small flat illustrations (blob + icon tile) that never block the main action."
      >
        <Both cols={2}>
          {() => (
            <div className="grid grid-cols-2 items-start gap-3">
              <EmptyState
                compact
                icon={Package}
                title="No products yet"
                body="Add your first item."
                action={
                  <Btn size="sm" icon={Plus}>
                    Add item
                  </Btn>
                }
              />
              <div className="space-y-3 pt-4">
                <div className="flex items-center gap-3">
                  <Spinner /> <span className="text-[13px]">Checking for update…</span>
                </div>
                <Progress value={62} />
                <div className="flex gap-2">
                  <div className="skeleton h-16 w-16 rounded-[18px]" />
                  <div className="skeleton h-16 w-16 rounded-[18px]" />
                  <div className="skeleton h-16 w-16 rounded-[18px]" />
                </div>
                <Note tone="red">Invalid UPI ID. It should look like name@bank</Note>
              </div>
            </div>
          )}
        </Both>
      </Spec>

      <Spec
        title="Receipt components"
        sub="Same data, four renderers. Optional fields (logo, address, GSTIN, customer, discount, tax, reference) disappear when empty."
      >
        <Stage
          className="flex flex-wrap items-start gap-5 rounded-[24px] bg-surface-3 p-5"
          state={{ store: { ...baseState().store, logo: { kind: "emoji", value: "🛒" } } }}
        >
          <div className="w-[320px]">
            <Label>Digital</Label>
            <Receipt s={baseState()} b={SAMPLE_BILLS[0]} format="digital" />
          </div>
          <div>
            <Label>58 mm thermal</Label>
            <Receipt s={baseState()} b={SAMPLE_BILLS[4]} format="58" />
          </div>
          <div>
            <Label>80 mm thermal</Label>
            <Receipt s={baseState()} b={SAMPLE_BILLS[0]} format="80" />
          </div>
          <div className="w-[360px]">
            <Label>PDF / A4</Label>
            <Receipt s={{ ...baseState(), taxOn: true }} b={SAMPLE_BILLS[2]} format="pdf" />
          </div>
        </Stage>
      </Spec>

      <Spec
        title="Charts"
        sub="Rounded bars and a soft area line. Colours come from tokens, so they stay readable in both themes. Tap a bar for its exact ₹ value."
      >
        <Both cols={2}>
          {() => (
            <div className="space-y-5">
              <BarChart
                data={MONTHLY.map((m) => ({ l: m.m.slice(0, 1), v: m.v }))}
                highlight={10}
                height={120}
              />
              <TrendChart data={DAILY} height={90} />
              <PaymentSplit
                parts={[
                  { l: "Cash", v: 39582, c: "var(--app-primary)" },
                  { l: "UPI", v: 36538, c: "var(--app-info)" },
                  { l: "Credit", v: 8530, c: "var(--app-warn)" },
                ]}
              />
            </div>
          )}
        </Both>
      </Spec>

      <Spec
        title="Image selection & QR"
        sub="Image tiles: 84 dp, 22 dp radius, source badge (Photo / 2D), selection ring + check. QR card is always on white for scanning, even in dark mode."
      >
        <Both cols={2}>
          {() => (
            <div className="flex flex-wrap items-center gap-3">
              {[
                ["/img/chicken.webp", "Photo", true],
                ["/img/chicken-flat.webp", "2D", false],
                ["/img/tomato.webp", "Photo", false],
              ].map(([src, l, on]) => (
                <div
                  key={src as string}
                  className={cx(
                    "relative h-[84px] w-[84px] overflow-hidden rounded-[22px] shadow-e1",
                    on && "ring-[3px] ring-primary",
                  )}
                >
                  <img src={src as string} alt="" className="h-full w-full object-cover" />
                  <span className="absolute bottom-1.5 left-1.5 rounded-full bg-black/55 px-1.5 py-0.5 text-[10px] font-bold text-white">
                    {l}
                  </span>
                  {on && (
                    <span className="absolute top-1.5 right-1.5 grid h-5 w-5 place-items-center rounded-full bg-primary text-on-primary">
                      <Check size={12} strokeWidth={3} />
                    </span>
                  )}
                </div>
              ))}
              <div className="skeleton h-[84px] w-[84px] rounded-[22px]" />
              <div className="rounded-[20px] bg-white p-2">
                <DemoQR size={84} />
              </div>
            </div>
          )}
        </Both>
      </Spec>
    </div>
  );
}
