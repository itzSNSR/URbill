# URbill — offline UI translation reference

**Source baseline:** [itzSNSR/URbill, commit a77c8ef](https://github.com/itzSNSR/URbill/tree/a77c8efb137a49759abf75e6f519e84ef7620ec1), the native Android UI testing build. The Kotlin source was inspected via GitHub. This reference contains **332 English labels and messages, translated into seven languages** (Malayalam `ml`, Hindi `hi`, Tamil `ta`, Telugu `te`, Arabic `ar`, Spanish `es`, French `fr`). English is the built-in fallback. These are AI-drafted translations, not certified or native-speaker-reviewed. This is a substantial starter glossary, **not a complete extraction or translation of every string in the app**. Long tutorial descriptions, dynamic messages, accessibility descriptions, some validation and simulated-state copy, and future screens still require translation and coverage review.

## Instructions for the Android agent

- Work in `D:\Projects\URbill`. Use the current native Kotlin source, not the React prototype as the runtime. Source paths are linked below. Latest owner decisions override older handoff text. The new-label section is prospective, not evidence that those controls already exist.
- No translation API, login, internet request or download is needed for these translations. Put default English in `app/src/main/res/values/strings.xml`, and the reviewed translations in `values-ml`, `values-hi`, `values-ta`, `values-te`, `values-ar`, `values-es`, `values-fr`. Use stable semantic resource IDs and `stringResource()`/`pluralStringResource()` in Compose; do not use literal English as a runtime lookup key. For non-Compose context use localized Android resources. Keep English fallback for missing resources. Add more languages later if approved.
- Scope: **app UI only** (navigation, labels, dialogs, tutorials, accessibility, errors). Do not translate or mutate product names, customer names, addresses, phone numbers, store names, custom categories, owner-defined charges, custom payment names, signatures, stored business data, existing bills, receipt document text, PDF/print output or exported files. Keep document rendering and UI status labels separate even if the same English text is used. Branding `URbill`, `SNSR`, UPI, GSTIN, PDF, CSV, JSON, XLSX, QR, standard unit abbreviations, URLs and codes are not translation targets. Translate user-facing words around these tokens only.
- Audit all screen and shared-component code, including text held in enums, tutorial sample definitions and computed strings. Exclude identifiers, route names, color tokens, sample product/customer names, technical constants and URLs. Split context-sensitive words into separate resources (e.g. `Custom` payment vs custom unit; `Clear` vs `Delete`; `Bill` vs the action of billing). Exact English matches may differ in capitalization; verify context, do not do blind search/replace. Preserve currently accurate English wording and revise outdated demo text when production behavior changes.
- Dynamic content: convert Kotlin interpolations into positional placeholders such as `%1$s` and `%2$d`; preserve the type and meaning across every locale. Use locale-aware plurals; do not concatenate English fragments or add an English `s`. Escape Android XML special characters (notably `&`, `<`, apostrophes) appropriately; preserve intentional line breaks. User-provided values must be inserted unchanged. Existing receipt/currency formatting must not change merely because the UI locale changes.
- Show native language names: English, മലയാളം, हिन्दी, தமிழ், తెలుగు, العربية, Español, Français. Include System Default and persist explicit user choice. Switch UI language without losing cart, drafts, navigation or business data. All available language resources work in airplane mode. No runtime translator or network permission needed for localization.
- Arabic: enable RTL support, use start/end padding/alignment, test mirrored navigation and mixed-direction product names/numbers. Test all scripts with appropriate system font fallbacks, text wrapping, small screens and 200% font scaling. Review financial wording with native speakers before declaring a locale production-ready. Where wording is too long, shorten it without changing meaning.
- Coverage gate: inspect remaining hard-coded UI strings, add their translations before claiming full support, run Android resource compilation and lint, test each locale offline and confirm receipt/PDF output and stored records are unchanged. Report uncovered keys honestly. Do not modify or publish the project just because this reference exists.

## Source files inspected

- [MainActivity.kt](https://github.com/itzSNSR/URbill/blob/a77c8ef/app/src/main/java/com/snsr/urbill/MainActivity.kt)
- [Shared UI kit](https://github.com/itzSNSR/URbill/blob/a77c8ef/app/src/main/java/com/snsr/urbill/ui/Kit.kt) and theme
- [All screen modules](https://github.com/itzSNSR/URbill/tree/a77c8ef/app/src/main/java/com/snsr/urbill/screens): Billing, Checkout, Receipts, History, Items, Stats, Scanner, Onboarding, Settings, Tutorials, Host, Util
- [Model and sample/tutorial data](https://github.com/itzSNSR/URbill/tree/a77c8ef/app/src/main/java/com/snsr/urbill/model)
- [AppStore.kt](https://github.com/itzSNSR/URbill/blob/a77c8ef/app/src/main/java/com/snsr/urbill/state/AppStore.kt)

## Translation tables

Every row is an English lookup phrase followed by the seven proposed translations. Use UTF-8. Preserve spelling and characters. Do not paste these Markdown tables into XML directly; convert to escaped string resources. Some English lookup phrases are normalized variants of the source and should be mapped by meaning.

### Navigation and shared actions (30)

| English | Malayalam (ml) | Hindi (hi) | Tamil (ta) | Telugu (te) | Arabic (ar) | Spanish (es) | French (fr) |
|---|---|---|---|---|---|---|---|
| Billing | ബില്ലിംഗ് | बिलिंग | பில்லிங் | బిల్లింగ్ | الفوترة | Facturación | Facturation |
| Items | ഉൽപ്പന്നങ്ങൾ | उत्पाद | பொருட்கள் | వస్తువులు | المنتجات | Productos | Produits |
| History | ബിൽ ചരിത്രം | बिल इतिहास | பில் வரலாறு | బిల్లు చరిత్ర | سجل الفواتير | Historial | Historique |
| Statistics | സ്ഥിതിവിവരക്കണക്കുകൾ | आँकड़े | புள்ளிவிவரங்கள் | గణాంకాలు | الإحصاءات | Estadísticas | Statistiques |
| Settings | ക്രമീകരണങ്ങൾ | सेटिंग्स | அமைப்புகள் | సెట్టింగ్‌లు | الإعدادات | Ajustes | Paramètres |
| Back | തിരികെ | वापस | பின் | వెనుకకు | رجوع | Atrás | Retour |
| Close | അടയ്ക്കുക | बंद करें | மூடு | మూసివేయి | إغلاق | Cerrar | Fermer |
| Cancel | റദ്ദാക്കുക | रद्द करें | ரத்து செய் | రద్దు చేయి | إلغاء | Cancelar | Annuler |
| Done | പൂർത്തിയായി | हो गया | முடிந்தது | పూర్తయింది | تم | Listo | Terminé |
| Save | സംരക്ഷിക്കുക | सहेजें | சேமி | సేవ్ చేయి | حفظ | Guardar | Enregistrer |
| Add | ചേർക്കുക | जोड़ें | சேர் | జోడించు | إضافة | Añadir | Ajouter |
| Edit | തിരുത്തുക | संपादित करें | திருத்து | సవరించు | تعديل | Editar | Modifier |
| Remove | നീക്കുക | हटाएँ | அகற்று | తొలగించు | إزالة | Quitar | Retirer |
| Delete | ഇല്ലാതാക്കുക | मिटाएँ | நீக்கு | తుడిచివేయి | حذف | Eliminar | Supprimer |
| Keep | നിലനിർത്തുക | रखें | வைத்திரு | ఉంచు | إبقاء | Conservar | Conserver |
| Clear | മായ്ക്കുക | साफ़ करें | அழி | క్లియర్ చేయి | مسح | Limpiar | Effacer |
| Clear all | എല്ലാം മായ്ക്കുക | सब साफ़ करें | அனைத்தையும் அழி | అన్నీ క్లియర్ చేయి | مسح الكل | Borrar todo | Tout effacer |
| Undo | പഴയപടിയാക്കുക | पूर्ववत करें | செயல்தவிர் | రద్దుచేసి మునుపటికి | تراجع | Deshacer | Annuler l’action |
| Reset | പുനഃക്രമീകരിക്കുക | रीसेट करें | மீட்டமை | రీసెట్ చేయి | إعادة ضبط | Restablecer | Réinitialiser |
| Retry | വീണ്ടും ശ്രമിക്കുക | फिर कोशिश करें | மீண்டும் முயல் | మళ్లీ ప్రయత్నించు | إعادة المحاولة | Reintentar | Réessayer |
| Search | തിരയുക | खोजें | தேடு | వెతుకు | بحث | Buscar | Rechercher |
| More options | കൂടുതൽ ഓപ്ഷനുകൾ | और विकल्प | மேலும் விருப்பங்கள் | మరిన్ని ఎంపికలు | خيارات إضافية | Más opciones | Plus d’options |
| Optional | ഐച്ഛികം | वैकल्पिक | விருப்பமானது | ఐచ్ఛికం | اختياري | Opcional | Facultatif |
| Default | സ്ഥിരസ്ഥിതി | डिफ़ॉल्ट | இயல்புநிலை | డిఫాల్ట్ | افتراضي | Predeterminado | Par défaut |
| All | എല്ലാം | सभी | அனைத்தும் | అన్నీ | الكل | Todos | Tout |
| On | ഓൺ | चालू | இயக்கு | ఆన్ | تشغيل | Activado | Activé |
| Off | ഓഫ് | बंद | முடக்கு | ఆఫ్ | إيقاف | Desactivado | Désactivé |
| Next | അടുത്തത് | आगे | அடுத்து | తదుపరి | التالي | Siguiente | Suivant |
| Skip | ഒഴിവാക്കുക | छोड़ें | தவிர் | దాటవేయి | تخطي | Omitir | Passer |
| Continue | തുടരുക | जारी रखें | தொடர் | కొనసాగించు | متابعة | Continuar | Continuer |

### Onboarding and demo (13)

| English | Malayalam (ml) | Hindi (hi) | Tamil (ta) | Telugu (te) | Arabic (ar) | Spanish (es) | French (fr) |
|---|---|---|---|---|---|---|---|
| Create store | കട സൃഷ്ടിക്കുക | दुकान बनाएँ | கடையை உருவாக்கு | దుకాణం సృష్టించు | إنشاء متجر | Crear tienda | Créer un magasin |
| Restore backup | ബാക്കപ്പ് പുനഃസ്ഥാപിക്കുക | बैकअप बहाल करें | காப்புப்பிரதியை மீட்டமை | బ్యాకప్ పునరుద్ధరించు | استعادة النسخة الاحتياطية | Restaurar copia | Restaurer la sauvegarde |
| Set up your store | നിങ്ങളുടെ കട ക്രമീകരിക്കുക | अपनी दुकान सेट करें | உங்கள் கடையை அமைக்கவும் | మీ దుకాణాన్ని ఏర్పాటు చేయండి | إعداد متجرك | Configura tu tienda | Configurez votre magasin |
| Store name | കടയുടെ പേര് | दुकान का नाम | கடையின் பெயர் | దుకాణం పేరు | اسم المتجر | Nombre de la tienda | Nom du magasin |
| Address | വിലാസം | पता | முகவரி | చిరునామా | العنوان | Dirección | Adresse |
| Phone number | ഫോൺ നമ്പർ | फ़ोन नंबर | தொலைபேசி எண் | ఫోన్ నంబర్ | رقم الهاتف | Número de teléfono | Numéro de téléphone |
| Store logo | കടയുടെ ലോഗോ | दुकान का लोगो | கடை லோகோ | దుకాణం లోగో | شعار المتجر | Logotipo de la tienda | Logo du magasin |
| Sample catalogue | മാതൃകാ ഉൽപ്പന്ന പട്ടിക | नमूना उत्पाद सूची | மாதிரிப் பொருள் பட்டியல் | నమూనా వస్తువుల జాబితా | كتالوج تجريبي | Catálogo de ejemplo | Catalogue d’exemple |
| Explore demo | ഡെമോ പരീക്ഷിക്കുക | डेमो देखें | டெமோவை முயலவும் | డెమోను ప్రయత్నించు | تجربة العرض التوضيحي | Explorar demo | Explorer la démo |
| Start real billing | യഥാർഥ ബില്ലിംഗ് തുടങ്ങുക | असली बिलिंग शुरू करें | உண்மையான பில்லிங்கைத் தொடங்கு | నిజమైన బిల్లింగ్ ప్రారంభించు | بدء الفوترة الفعلية | Iniciar facturación real | Démarrer la facturation réelle |
| Demo catalogue | ഡെമോ ഉൽപ്പന്ന പട്ടിക | डेमो उत्पाद सूची | டெமோ பொருள் பட்டியல் | డెమో వస్తువుల జాబితా | كتالوج تجريبي | Catálogo de demostración | Catalogue de démonstration |
| Demo | ഡെമോ | डेमो | டெமோ | డెమో | تجريبي | Demo | Démo |
| Sample data | മാതൃകാ ഡാറ്റ | नमूना डेटा | மாதிரித் தரவு | నమూనా డేటా | بيانات تجريبية | Datos de ejemplo | Données d’exemple |

### Billing and categories (32)

| English | Malayalam (ml) | Hindi (hi) | Tamil (ta) | Telugu (te) | Arabic (ar) | Spanish (es) | French (fr) |
|---|---|---|---|---|---|---|---|
| New bill | പുതിയ ബിൽ | नया बिल | புதிய பில் | కొత్త బిల్లు | فاتورة جديدة | Nueva factura | Nouvelle facture |
| Current bill | നിലവിലെ ബിൽ | मौजूदा बिल | தற்போதைய பில் | ప్రస్తుత బిల్లు | الفاتورة الحالية | Factura actual | Facture en cours |
| View Bill | ബിൽ കാണുക | बिल देखें | பில்லைப் பார் | బిల్లు చూడు | عرض الفاتورة | Ver factura | Voir la facture |
| List | പട്ടിക | सूची | பட்டியல் | జాబితా | قائمة | Lista | Liste |
| Grid | ഗ്രിഡ് | ग्रिड | கட்டம் | గ్రిడ్ | شبكة | Cuadrícula | Grille |
| List layout | പട്ടിക രൂപം | सूची लेआउट | பட்டியல் அமைப்பு | జాబితా అమరిక | عرض القائمة | Vista de lista | Vue liste |
| Grid layout | ഗ്രിഡ് രൂപം | ग्रिड लेआउट | கட்ட அமைப்பு | గ్రిడ్ అమరిక | عرض الشبكة | Vista de cuadrícula | Vue grille |
| Search products or barcode | ഉൽപ്പന്നമോ ബാർകോഡോ തിരയുക | उत्पाद या बारकोड खोजें | பொருள் அல்லது பார்கோடைத் தேடு | వస్తువు లేదా బార్‌కోడ్ వెతుకు | ابحث عن منتج أو رمز شريطي | Buscar productos o código de barras | Rechercher un produit ou un code-barres |
| No matching products | പൊരുത്തപ്പെടുന്ന ഉൽപ്പന്നങ്ങളില്ല | कोई मिलता-जुलता उत्पाद नहीं | பொருந்தும் பொருட்கள் இல்லை | సరిపోలే వస్తువులు లేవు | لا توجد منتجات مطابقة | No hay productos coincidentes | Aucun produit correspondant |
| Add your first product | ആദ്യ ഉൽപ്പന്നം ചേർക്കുക | अपना पहला उत्पाद जोड़ें | முதல் பொருளைச் சேர் | మొదటి వస్తువును జోడించు | أضف منتجك الأول | Añade tu primer producto | Ajoutez votre premier produit |
| Add Item | ഉൽപ്പന്നം ചേർക്കുക | उत्पाद जोड़ें | பொருளைச் சேர் | వస్తువును జోడించు | إضافة منتج | Añadir producto | Ajouter un produit |
| Add existing items | നിലവിലുള്ള ഉൽപ്പന്നങ്ങൾ ചേർക്കുക | मौजूदा उत्पाद जोड़ें | ஏற்கெனவே உள்ள பொருட்களைச் சேர் | ఉన్న వస్తువులను జోడించు | إضافة منتجات موجودة | Añadir productos existentes | Ajouter des produits existants |
| Categories | വിഭാഗങ്ങൾ | श्रेणियाँ | பிரிவுகள் | వర్గాలు | الفئات | Categorías | Catégories |
| Category name | വിഭാഗത്തിന്റെ പേര് | श्रेणी का नाम | பிரிவின் பெயர் | వర్గం పేరు | اسم الفئة | Nombre de categoría | Nom de la catégorie |
| Manage categories | വിഭാഗങ്ങൾ നിയന്ത്രിക്കുക | श्रेणियाँ प्रबंधित करें | பிரிவுகளை நிர்வகி | వర్గాలను నిర్వహించు | إدارة الفئات | Gestionar categorías | Gérer les catégories |
| Add category | വിഭാഗം ചേർക്കുക | श्रेणी जोड़ें | பிரிவைச் சேர் | వర్గాన్ని జోడించు | إضافة فئة | Añadir categoría | Ajouter une catégorie |
| New category | പുതിയ വിഭാഗം | नई श्रेणी | புதிய பிரிவு | కొత్త వర్గం | فئة جديدة | Nueva categoría | Nouvelle catégorie |
| Rename category | വിഭാഗത്തിന്റെ പേര് മാറ്റുക | श्रेणी का नाम बदलें | பிரிவின் பெயரை மாற்று | వర్గం పేరు మార్చు | إعادة تسمية الفئة | Renombrar categoría | Renommer la catégorie |
| Reorder categories | വിഭാഗങ്ങളുടെ ക്രമം മാറ്റുക | श्रेणियों का क्रम बदलें | பிரிவுகளின் வரிசையை மாற்று | వర్గాల క్రమాన్ని మార్చు | إعادة ترتيب الفئات | Reordenar categorías | Réorganiser les catégories |
| Delete category | വിഭാഗം ഇല്ലാതാക്കുക | श्रेणी मिटाएँ | பிரிவை நீக்கு | వర్గాన్ని తొలగించు | حذف الفئة | Eliminar categoría | Supprimer la catégorie |
| Default category | സ്ഥിരസ്ഥിതി വിഭാഗം | डिफ़ॉल्ट श्रेणी | இயல்புநிலைப் பிரிவு | డిఫాల్ట్ వర్గం | الفئة الافتراضية | Categoría predeterminada | Catégorie par défaut |
| Set as default | സ്ഥിരസ്ഥിതിയാക്കുക | डिफ़ॉल्ट बनाएँ | இயல்புநிலையாக அமை | డిఫాల్ట్‌గా సెట్ చేయి | تعيين كافتراضي | Establecer como predeterminado | Définir par défaut |
| Quantity | അളവ് | मात्रा | அளவு | పరిమాణం | الكمية | Cantidad | Quantité |
| Decrease | കുറയ്ക്കുക | घटाएँ | குறை | తగ్గించు | تقليل | Disminuir | Diminuer |
| Increase | കൂട്ടുക | बढ़ाएँ | அதிகரி | పెంచు | زيادة | Aumentar | Augmenter |
| Edit rate | നിരക്ക് തിരുത്തുക | दर बदलें | விலையைத் திருத்து | ధరను సవరించు | تعديل السعر | Editar tarifa | Modifier le tarif |
| Custom Price | ഇഷ്ടാനുസൃത വില | कस्टम मूल्य | தனிப்பயன் விலை | అనుకూల ధర | سعر مخصص | Precio personalizado | Prix personnalisé |
| Final selling price | അന്തിമ വിൽപ്പന വില | अंतिम बिक्री मूल्य | இறுதி விற்பனை விலை | తుది విక్రయ ధర | سعر البيع النهائي | Precio final de venta | Prix de vente final |
| Keep Custom Total | നിശ്ചയിച്ച മൊത്തം നിലനിർത്തുക | कस्टम कुल रखें | தனிப்பயன் மொத்தத்தை வைத்திரு | అనుకూల మొత్తాన్ని ఉంచు | إبقاء الإجمالي المخصص | Mantener total personalizado | Conserver le total personnalisé |
| Recalculate | വീണ്ടും കണക്കാക്കുക | फिर गणना करें | மீண்டும் கணக்கிடு | మళ్లీ లెక్కించు | إعادة الحساب | Recalcular | Recalculer |
| Clear current bill | നിലവിലെ ബിൽ മായ്ക്കുക | मौजूदा बिल साफ़ करें | தற்போதைய பில்லை அழி | ప్రస్తుత బిల్లును క్లియర్ చేయి | مسح الفاتورة الحالية | Vaciar factura actual | Vider la facture en cours |
| Bill is empty | ബിൽ ശൂന്യമാണ് | बिल खाली है | பில் காலியாக உள்ளது | బిల్లు ఖాళీగా ఉంది | الفاتورة فارغة | La factura está vacía | La facture est vide |

### Products and editor (50)

| English | Malayalam (ml) | Hindi (hi) | Tamil (ta) | Telugu (te) | Arabic (ar) | Spanish (es) | French (fr) |
|---|---|---|---|---|---|---|---|
| New product | പുതിയ ഉൽപ്പന്നം | नया उत्पाद | புதிய பொருள் | కొత్త వస్తువు | منتج جديد | Nuevo producto | Nouveau produit |
| Edit product | ഉൽപ്പന്നം തിരുത്തുക | उत्पाद संपादित करें | பொருளைத் திருத்து | వస్తువును సవరించు | تعديل المنتج | Editar producto | Modifier le produit |
| Save product | ഉൽപ്പന്നം സംരക്ഷിക്കുക | उत्पाद सहेजें | பொருளைச் சேமி | వస్తువును సేవ్ చేయి | حفظ المنتج | Guardar producto | Enregistrer le produit |
| Save changes | മാറ്റങ്ങൾ സംരക്ഷിക്കുക | बदलाव सहेजें | மாற்றங்களைச் சேமி | మార్పులను సేవ్ చేయి | حفظ التغييرات | Guardar cambios | Enregistrer les modifications |
| Product name | ഉൽപ്പന്നത്തിന്റെ പേര് | उत्पाद का नाम | பொருளின் பெயர் | వస్తువు పేరు | اسم المنتج | Nombre del producto | Nom du produit |
| Sell By | വിൽപ്പന അളവുകോൽ | बिक्री की इकाई | விற்பனை அலகு | విక్రయ యూనిట్ | وحدة البيع | Unidad de venta | Unité de vente |
| Item | എണ്ണം | नग | எண்ணிக்கை | సంఖ్య | بالقطعة | Unidad | Unité |
| Weight | ഭാരം | वज़न | எடை | బరువు | الوزن | Peso | Poids |
| Volume | അളവ് (ദ്രാവകം) | आयतन | கொள்ளளவு | ఘనపరిమాణం | الحجم | Volumen | Volume |
| Length | നീളം | लंबाई | நீளம் | పొడవు | الطول | Longitud | Longueur |
| Time | സമയം | समय | நேரம் | సమయం | الوقت | Tiempo | Temps |
| Custom | ഇഷ്ടാനുസൃതം | कस्टम | தனிப்பயன் | అనుకూలం | مخصص | Personalizado | Personnalisé |
| Unit name | അളവുകോലിന്റെ പേര് | इकाई का नाम | அலகின் பெயர் | యూనిట్ పేరు | اسم الوحدة | Nombre de unidad | Nom de l’unité |
| piece | എണ്ണം | नग | துண்டு | ముక్క | قطعة | pieza | pièce |
| kilogram | കിലോഗ്രാം | किलोग्राम | கிலோகிராம் | కిలోగ్రాము | كيلوغرام | kilogramo | kilogramme |
| gram | ഗ്രാം | ग्राम | கிராம் | గ్రాము | غرام | gramo | gramme |
| milligram | മില്ലിഗ്രാം | मिलीग्राम | மில்லிகிராம் | మిల్లీగ్రాము | ميليغرام | miligramo | milligramme |
| litre | ലിറ്റർ | लीटर | லிட்டர் | లీటరు | لتر | litro | litre |
| millilitre | മില്ലിലിറ്റർ | मिलीलीटर | மில்லிலிட்டர் | మిల్లీలీటరు | مليلتر | mililitro | millilitre |
| metre | മീറ്റർ | मीटर | மீட்டர் | మీటరు | متر | metro | mètre |
| centimetre | സെന്റിമീറ്റർ | सेंटीमीटर | சென்டிமீட்டர் | సెంటీమీటరు | سنتيمتر | centímetro | centimètre |
| foot | അടി | फ़ुट | அடி | అడుగు | قدم | pie | pied |
| dozen | ഡസൻ | दर्जन | டஜன் | డజను | دزينة | docena | douzaine |
| pair | ജോഡി | जोड़ी | ஜோடி | జత | زوج | par | paire |
| packet | പാക്കറ്റ് | पैकेट | பொட்டலம் | ప్యాకెట్ | عبوة | paquete | paquet |
| box | പെട്ടി | डिब्बा | பெட்டி | పెట్టె | صندوق | caja | boîte |
| minute | മിനിറ്റ് | मिनट | நிமிடம் | నిమిషం | دقيقة | minuto | minute |
| hour | മണിക്കൂർ | घंटा | மணி | గంట | ساعة | hora | heure |
| day | ദിവസം | दिन | நாள் | రోజు | يوم | día | jour |
| Price | വില | मूल्य | விலை | ధర | السعر | Precio | Prix |
| Cost price | വാങ്ങിയ വില | लागत मूल्य | கொள்முதல் விலை | కొనుగోలు ధర | سعر التكلفة | Precio de coste | Prix de revient |
| Open price | വിൽപ്പന സമയത്ത് നിശ്ചയിക്കുന്ന വില | बिक्री पर तय मूल्य | விற்பனையின்போது நிர்ணயிக்கும் விலை | అమ్మకం సమయంలో నిర్ణయించే ధర | سعر يحدد عند البيع | Precio abierto | Prix libre |
| Billing preview | ബില്ലിംഗ് മാതൃക | बिलिंग पूर्वावलोकन | பில்லிங் முன்னோட்டம் | బిల్లింగ్ ప్రివ్యూ | معاينة الفوترة | Vista previa de facturación | Aperçu de facturation |
| Visual | ചിത്രം | दृश्य | தோற்றம் | దృశ్యం | المظهر | Imagen | Visuel |
| Search online | ഓൺലൈനിൽ തിരയുക | ऑनलाइन खोजें | இணையத்தில் தேடு | ఆన్‌లైన్‌లో వెతుకు | بحث عبر الإنترنت | Buscar en línea | Rechercher en ligne |
| Image URL | ചിത്രത്തിന്റെ URL | चित्र का URL | பட URL | చిత్ర URL | رابط الصورة | URL de imagen | URL de l’image |
| Gallery | ഗാലറി | गैलरी | படத்தொகுப்பு | గ్యాలరీ | معرض الصور | Galería | Galerie |
| Remove image | ചിത്രം നീക്കുക | चित्र हटाएँ | படத்தை அகற்று | చిత్రాన్ని తొలగించు | إزالة الصورة | Quitar imagen | Retirer l’image |
| Crop image | ചിത്രം മുറിക്കുക | चित्र काटें | படத்தை வெட்டு | చిత్రాన్ని కత్తిరించు | اقتصاص الصورة | Recortar imagen | Recadrer l’image |
| Rotate | തിരിക്കുക | घुमाएँ | சுழற்று | తిప్పు | تدوير | Girar | Pivoter |
| Colour | നിറം | रंग | நிறம் | రంగు | اللون | Color | Couleur |
| Custom colour | ഇഷ്ടാനുസൃത നിറം | कस्टम रंग | தனிப்பயன் நிறம் | అనుకూల రంగు | لون مخصص | Color personalizado | Couleur personnalisée |
| Special Pricing | പ്രത്യേക വിലനിർണ്ണയം | विशेष मूल्य निर्धारण | சிறப்பு விலை | ప్రత్యేక ధర | تسعير خاص | Precios especiales | Tarifs spéciaux |
| Remove rule | നിയമം നീക്കുക | नियम हटाएँ | விதியை அகற்று | నియమాన్ని తొలగించు | إزالة القاعدة | Quitar regla | Retirer la règle |
| Barcodes | ബാർകോഡുകൾ | बारकोड | பார்கோடுகள் | బార్‌కోడ్‌లు | الرموز الشريطية | Códigos de barras | Codes-barres |
| Enter barcode | ബാർകോഡ് നൽകുക | बारकोड दर्ज करें | பார்கோடை உள்ளிடு | బార్‌కోడ్ నమోదు చేయి | أدخل الرمز الشريطي | Introducir código de barras | Saisir le code-barres |
| Remove barcode | ബാർകോഡ് നീക്കുക | बारकोड हटाएँ | பார்கோடை அகற்று | బార్‌కోడ్ తొలగించు | إزالة الرمز الشريطي | Quitar código de barras | Retirer le code-barres |
| Duplicate | പകർപ്പ് സൃഷ്ടിക്കുക | प्रतिलिपि बनाएँ | நகலெடு | నకలు చేయి | نسخ | Duplicar | Dupliquer |
| Archive product | ഉൽപ്പന്നം ആർക്കൈവ് ചെയ്യുക | उत्पाद आर्काइव करें | பொருளைக் காப்பகப்படுத்து | వస్తువును ఆర్కైవ్ చేయి | أرشفة المنتج | Archivar producto | Archiver le produit |
| Delete product | ഉൽപ്പന്നം ഇല്ലാതാക്കുക | उत्पाद मिटाएँ | பொருளை நீக்கு | వస్తువును తొలగించు | حذف المنتج | Eliminar producto | Supprimer le produit |

### Cart and payment (UI only) (33)

| English | Malayalam (ml) | Hindi (hi) | Tamil (ta) | Telugu (te) | Arabic (ar) | Spanish (es) | French (fr) |
|---|---|---|---|---|---|---|---|
| Edit Price | വില തിരുത്തുക | मूल्य बदलें | விலையைத் திருத்து | ధరను సవరించు | تعديل السعر | Editar precio | Modifier le prix |
| Remove item | ഉൽപ്പന്നം നീക്കുക | उत्पाद हटाएँ | பொருளை அகற்று | వస్తువును తొలగించు | إزالة المنتج | Quitar producto | Retirer le produit |
| Remove All | എല്ലாம் நீക്കുക | सब हटाएँ | அனைத்தையும் அகற்று | అన్నీ తొలగించు | إزالة الكل | Quitar todo | Tout retirer |
| Subtotal | ഉപമൊത്തം | उप-योग | துணை மொத்தம் | ఉపమొత్తం | المجموع الفرعي | Subtotal | Sous-total |
| Discount | വിലക്കുറവ് | छूट | தள்ளுபடி | తగ్గింపు | الخصم | Descuento | Remise |
| Discount percentage | വിലക്കുറവ് ശതമാനം | छूट का प्रतिशत | தள்ளுபடி சதவீதம் | తగ్గింపు శాతం | نسبة الخصم | Porcentaje de descuento | Pourcentage de remise |
| Discount amount | വിലക്കുറവ് തുക | छूट की राशि | தள்ளுபடித் தொகை | తగ్గింపు మొత్తం | مبلغ الخصم | Importe del descuento | Montant de la remise |
| Grand total | ആകെ തുക | कुल राशि | மொத்தத் தொகை | మొత్తం | الإجمالي النهائي | Total general | Total général |
| Total | ആകെ | कुल | மொத்தம் | మొత్తం | الإجمالي | Total | Total |
| Customer | ഉപഭോക്താവ് | ग्राहक | வாடிக்கையாளர் | వినియోగదారు | العميل | Cliente | Client |
| Customer name | ഉപഭോക്താവിന്റെ പേര് | ग्राहक का नाम | வாடிக்கையாளர் பெயர் | వినియోగదారు పేరు | اسم العميل | Nombre del cliente | Nom du client |
| WhatsApp number | വാട്സ്ആപ്പ് നമ്പർ | WhatsApp नंबर | WhatsApp எண் | WhatsApp నంబర్ | رقم واتساب | Número de WhatsApp | Numéro WhatsApp |
| Both fields are optional | രണ്ട് വിവരങ്ങളും ഐച്ഛികമാണ് | दोनों फ़ील्ड वैकल्पिक हैं | இரண்டு புலங்களும் விருப்பமானவை | రెండు ఫీల్డ్‌లు ఐచ్ఛికం | كلا الحقلين اختياريان | Ambos campos son opcionales | Les deux champs sont facultatifs |
| Checkout | പേയ്മെന്റ് | भुगतान | கட்டணம் | చెల్లింపు | الدفع | Cobrar | Encaisser |
| Payment method | പേയ്മെന്റ് രീതി | भुगतान का तरीका | கட்டண முறை | చెల్లింపు పద్ధతి | طريقة الدفع | Método de pago | Mode de paiement |
| Cash | പണം | नकद | ரொக்கம் | నగదు | نقدًا | Efectivo | Espèces |
| Credit | കടം | उधार | கடன் | అప్పు | آجل | Crédito | Crédit |
| Pay later | പിന്നീട് അടയ്ക്കുക | बाद में भुगतान करें | பிறகு செலுத்து | తర్వాత చెల్లించు | الدفع لاحقًا | Pagar después | Payer plus tard |
| Paid now | ഇപ്പോൾ അടച്ചത് | अभी भुगतान | இப்போது செலுத்தியது | ఇప్పుడు చెల్లించినది | مدفوع الآن | Pagado ahora | Payé maintenant |
| Amount received | ലഭിച്ച തുക | प्राप्त राशि | பெற்ற தொகை | అందుకున్న మొత్తం | المبلغ المستلم | Importe recibido | Montant reçu |
| Change to return | തിരികെ നൽകേണ്ട ബാക്കി | वापस देने की राशि | திருப்பித் தர வேண்டிய மீதி | తిరిగి ఇవ్వాల్సిన చిల్లర | الباقي للعميل | Cambio a devolver | Monnaie à rendre |
| Exact | കൃത്യമായ തുക | सटीक राशि | சரியான தொகை | ఖచ్చితమైన మొత్తం | المبلغ الدقيق | Importe exacto | Montant exact |
| Outstanding | അടയ്ക്കാനുള്ള ബാക്കി | बकाया | நிலுவை | బకాయి | المبلغ المستحق | Pendiente | Solde dû |
| Amount paid now | ഇപ്പോൾ അടയ്ക്കുന്ന തുക | अभी चुकाई गई राशि | இப்போது செலுத்தும் தொகை | ఇప్పుడు చెల్లించే మొత్తం | المبلغ المدفوع الآن | Importe pagado ahora | Montant payé maintenant |
| Show Payment QR | പേയ്മെന്റ് QR കാണിക്കുക | भुगतान QR दिखाएँ | கட்டண QR ஐக் காட்டு | చెల్లింపు QR చూపించు | عرض رمز QR للدفع | Mostrar QR de pago | Afficher le QR de paiement |
| Hide QR | QR മറയ്ക്കുക | QR छिपाएँ | QR ஐ மறை | QR దాచు | إخفاء رمز QR | Ocultar QR | Masquer le QR |
| Shopkeeper confirmation only | കടയുടമയുടെ സ്ഥിരീകരണം മാത്രം | केवल दुकानदार की पुष्टि | கடைக்காரரின் உறுதிப்படுத்தல் மட்டும் | దుకాణదారు నిర్ధారణ మాత్రమే | تأكيد صاحب المتجر فقط | Solo confirmación del comerciante | Confirmation du commerçant uniquement |
| Confirm payment? | പേയ്മെന്റ് സ്ഥിരീകരിക്കണോ? | भुगतान की पुष्टि करें? | கட்டணத்தை உறுதிசெய்யவா? | చెల్లింపును నిర్ధారించాలా? | تأكيد الدفع؟ | ¿Confirmar pago? | Confirmer le paiement ? |
| I received it | പണം ലഭിച്ചു | मुझे भुगतान मिल गया | பணம் பெற்றேன் | నాకు చెల్లింపు అందింది | استلمت المبلغ | He recibido el pago | J’ai reçu le paiement |
| Not yet | ഇതുവരെ ഇല്ല | अभी नहीं | இன்னும் இல்லை | ఇంకా లేదు | ليس بعد | Todavía no | Pas encore |
| Bill complete | ബിൽ പൂർത്തിയായി | बिल पूरा हुआ | பில் முடிந்தது | బిల్లు పూర్తయింది | اكتملت الفاتورة | Factura completada | Facture terminée |
| Bill saved | ബിൽ സംരക്ഷിച്ചു | बिल सहेजा गया | பில் சேமிக்கப்பட்டது | బిల్లు సేవ్ అయింది | تم حفظ الفاتورة | Factura guardada | Facture enregistrée |
| Back to billing | ബില്ലിംഗിലേക്ക് മടങ്ങുക | बिलिंग पर लौटें | பில்லிங்கிற்குத் திரும்பு | బిల్లింగ్‌కు తిరిగి వెళ్లు | العودة إلى الفوترة | Volver a facturación | Retour à la facturation |

### History, receipt actions and status UI (37)

| English | Malayalam (ml) | Hindi (hi) | Tamil (ta) | Telugu (te) | Arabic (ar) | Spanish (es) | French (fr) |
|---|---|---|---|---|---|---|---|
| Paid | അടച്ചു | भुगतान किया | செலுத்தப்பட்டது | చెల్లించబడింది | مدفوع | Pagado | Payé |
| Unpaid | അടച്ചിട്ടില്ല | अवैतनिक | செலுத்தப்படவில்லை | చెల్లించలేదు | غير مدفوع | No pagado | Impayé |
| Partially paid | ഭാഗികമായി അടച്ചു | आंशिक भुगतान | பகுதியாகச் செலுத்தப்பட்டது | పాక్షికంగా చెల్లించారు | مدفوع جزئيًا | Pagado parcialmente | Partiellement payé |
| Pending | തീർപ്പാകാത്തത് | लंबित | நிலுவையில் | పెండింగ్‌లో | قيد الانتظار | Pendiente | En attente |
| Refunded | പണം തിരികെ നൽകി | राशि लौटाई गई | பணம் திருப்பப்பட்டது | డబ్బు తిరిగి ఇచ్చారు | مسترد | Reembolsado | Remboursé |
| Cancelled | റദ്ദാക്കി | रद्द किया गया | ரத்து செய்யப்பட்டது | రద్దయింది | ملغاة | Cancelado | Annulé |
| Failed | പരാജയപ്പെട്ടു | विफल | தோல்வியடைந்தது | విఫలమైంది | فشل | Fallido | Échoué |
| Receipt | രസീത് | रसीद | ரசீது | రసీదు | إيصال | Recibo | Reçu |
| View receipt | രസീത് കാണുക | रसीद देखें | ரசீதைப் பார் | రసీదు చూడు | عرض الإيصال | Ver recibo | Voir le reçu |
| Receipt actions | രസീത് ഓപ്ഷനുകൾ | रसीद के विकल्प | ரசீது விருப்பங்கள் | రసీదు ఎంపికలు | خيارات الإيصال | Acciones del recibo | Actions du reçu |
| Save PDF | PDF സംരക്ഷിക്കുക | PDF सहेजें | PDF சேமி | PDF సేవ్ చేయి | حفظ PDF | Guardar PDF | Enregistrer le PDF |
| Share PDF | PDF പങ്കിടുക | PDF साझा करें | PDF பகிர் | PDF పంచుకో | مشاركة PDF | Compartir PDF | Partager le PDF |
| Share Text | ടെക്സ്റ്റ് പങ്കിടുക | टेक्स्ट साझा करें | உரையைப் பகிர் | టెక్స్ట్ పంచుకో | مشاركة النص | Compartir texto | Partager le texte |
| Print | പ്രിന്റ് ചെയ്യുക | प्रिंट करें | அச்சிடு | ముద్రించు | طباعة | Imprimir | Imprimer |
| Share | പങ്കിടുക | साझा करें | பகிர் | పంచుకో | مشاركة | Compartir | Partager |
| Filter | ഫിൽട്ടർ | फ़िल्टर | வடிகட்டி | ఫిల్టర్ | تصفية | Filtrar | Filtrer |
| Sort bills | ബില്ലുകളുടെ ക്രമം മാറ്റുക | बिल क्रमबद्ध करें | பில்களை வரிசைப்படுத்து | బిల్లులను క్రమబద్ధీకరించు | ترتيب الفواتير | Ordenar facturas | Trier les factures |
| Newest first | പുതിയത് ആദ്യം | नवीनतम पहले | புதியவை முதலில் | కొత్తవి ముందు | الأحدث أولًا | Más recientes primero | Plus récentes d’abord |
| Oldest first | പഴയത് ആദ്യം | सबसे पुराने पहले | பழையவை முதலில் | పాతవి ముందు | الأقدم أولًا | Más antiguas primero | Plus anciennes d’abord |
| Highest amount | ഏറ്റവും കൂടിയ തുക | सबसे अधिक राशि | அதிகத் தொகை | అత్యధిక మొత్తం | أعلى مبلغ | Importe más alto | Montant le plus élevé |
| Lowest amount | ഏറ്റവും കുറഞ്ഞ തുക | सबसे कम राशि | குறைந்தத் தொகை | అత్యల్ప మొత్తం | أقل مبلغ | Importe más bajo | Montant le plus bas |
| Search bill number or customer | ബിൽ നമ്പറോ ഉപഭോക്താവിനെയോ തിരയുക | बिल नंबर या ग्राहक खोजें | பில் எண் அல்லது வாடிக்கையாளரைத் தேடு | బిల్లు నంబర్ లేదా వినియోగదారుని వెతుకు | ابحث برقم الفاتورة أو العميل | Buscar número de factura o cliente | Rechercher un numéro de facture ou un client |
| No bills here | ഇവിടെ ബില്ലുകളില്ല | यहाँ कोई बिल नहीं | இங்கு பில்கள் இல்லை | ఇక్కడ బిల్లులు లేవు | لا توجد فواتير هنا | No hay facturas aquí | Aucune facture ici |
| Archive | ആർക്കൈവ് ചെയ്യുക | आर्काइव करें | காப்பகப்படுத்து | ఆర్కైవ్ చేయి | أرشفة | Archivar | Archiver |
| Unarchive | ആർക്കൈവിൽ നിന്ന് തിരിച്ചെടുക്കുക | आर्काइव से निकालें | காப்பகத்திலிருந்து மீட்டெடு | ఆర్కైవ్ నుంచి తీసివేయి | إلغاء الأرشفة | Desarchivar | Désarchiver |
| Archived Bills | ആർക്കൈവ് ചെയ്ത ബില്ലുകൾ | आर्काइव किए गए बिल | காப்பகப்படுத்திய பில்கள் | ఆర్కైవ్ చేసిన బిల్లులు | الفواتير المؤرشفة | Facturas archivadas | Factures archivées |
| Settle credit | കടം തീർക്കുക | उधार चुकाएँ | கடனைத் தீர்க்கவும் | అప్పు తీర్చు | تسوية الدين | Liquidar crédito | Régler le crédit |
| Record payment | പേയ്മെന്റ് രേഖപ്പെടുത്തുക | भुगतान दर्ज करें | கட்டணத்தைப் பதிவு செய் | చెల్లింపును నమోదు చేయి | تسجيل الدفع | Registrar pago | Enregistrer le paiement |
| Mark as paid | അടച്ചതായി രേഖപ്പെടുത്തുക | भुगतान किया हुआ चिह्नित करें | செலுத்தியதாகக் குறி | చెల్లించినట్లు గుర్తించు | تحديد كمدفوع | Marcar como pagado | Marquer comme payé |
| Cancel bill | ബിൽ റദ്ദാക്കുക | बिल रद्द करें | பில்லை ரத்து செய் | బిల్లును రద్దు చేయి | إلغاء الفاتورة | Cancelar factura | Annuler la facture |
| Import History | ബിൽ ചരിത്രം ഇമ്പോർട്ട് ചെയ്യുക | बिल इतिहास आयात करें | பில் வரலாற்றை இறக்குமதி செய் | బిల్లు చరిత్రను దిగుమతి చేయి | استيراد السجل | Importar historial | Importer l’historique |
| Export History | ബിൽ ചരിത്രം എക്സ്പോർട്ട് ചെയ്യുക | बिल इतिहास निर्यात करें | பில் வரலாற்றை ஏற்றுமதி செய் | బిల్లు చరిత్రను ఎగుమతి చేయి | تصدير السجل | Exportar historial | Exporter l’historique |
| Import | ഇമ്പോർട്ട് ചെയ്യുക | आयात करें | இறக்குமதி செய் | దిగుమతి చేయి | استيراد | Importar | Importer |
| Export | എക്സ്പോർട്ട് ചെയ്യുക | निर्यात करें | ஏற்றுமதி செய் | ఎగుమతి చేయి | تصدير | Exportar | Exporter |
| Format | ഫോർമാറ്റ് | प्रारूप | வடிவம் | ఫార్మాట్ | التنسيق | Formato | Format |
| Preview | മുൻകാഴ്ച | पूर्वावलोकन | முன்னோட்டம் | ప్రివ్యూ | معاينة | Vista previa | Aperçu |
| Include archived bills | ആർക്കൈവ് ചെയ്ത ബില്ലുകളും ഉൾപ്പെടുത്തുക | आर्काइव किए गए बिल शामिल करें | காப்பக பில்களையும் சேர் | ఆర్కైవ్ చేసిన బిల్లులను చేర్చు | تضمين الفواتير المؤرشفة | Incluir facturas archivadas | Inclure les factures archivées |

### Statistics (18)

| English | Malayalam (ml) | Hindi (hi) | Tamil (ta) | Telugu (te) | Arabic (ar) | Spanish (es) | French (fr) |
|---|---|---|---|---|---|---|---|
| Today | ഇന്ന് | आज | இன்று | ఈరోజు | اليوم | Hoy | Aujourd’hui |
| Yesterday | ഇന്നലെ | कल | நேற்று | నిన్న | أمس | Ayer | Hier |
| This week | ഈ ആഴ്ച | इस सप्ताह | இந்த வாரம் | ఈ వారం | هذا الأسبوع | Esta semana | Cette semaine |
| This month | ഈ മാസം | इस महीने | இந்த மாதம் | ఈ నెల | هذا الشهر | Este mes | Ce mois-ci |
| Net sales | അറ്റ വിൽപ്പന | शुद्ध बिक्री | நிகர விற்பனை | నికర అమ్మకాలు | صافي المبيعات | Ventas netas | Ventes nettes |
| Gross sales | മൊത്ത വിൽപ്പന | सकल बिक्री | மொத்த விற்பனை | స్థూల అమ్మకాలు | إجمالي المبيعات | Ventas brutas | Ventes brutes |
| Discounts | വിലക്കുറവുകൾ | छूट | தள்ளுபடிகள் | తగ్గింపులు | الخصومات | Descuentos | Remises |
| Collected | ലഭിച്ച തുക | वसूली गई राशि | வசூலித்த தொகை | వసూలైన మొత్తం | المبلغ المحصل | Cobrado | Encaissé |
| Refunds | തിരികെ നൽകിയ തുക | वापस की गई राशि | திருப்பித் தந்த தொகை | తిరిగి ఇచ్చిన మొత్తం | المبالغ المستردة | Reembolsos | Remboursements |
| Bills | ബില്ലുകൾ | बिल | பில்கள் | బిల్లులు | الفواتير | Facturas | Factures |
| Average bill | ശരാശരി ബിൽ തുക | औसत बिल | சராசரி பில் | సగటు బిల్లు | متوسط الفاتورة | Factura media | Facture moyenne |
| Estimated profit | കണക്കാക്കിയ ലാഭം | अनुमानित लाभ | மதிப்பிடப்பட்ட லாபம் | అంచనా లాభం | الربح المقدر | Beneficio estimado | Bénéfice estimé |
| Hourly sales | മണിക്കൂർ അടിസ്ഥാനത്തിലുള്ള വിൽപ്പന | घंटेवार बिक्री | மணிநேர விற்பனை | గంటల వారీ అమ్మకాలు | المبيعات بالساعة | Ventas por hora | Ventes par heure |
| 30-day trend | 30 ദിവസത്തെ പ്രവണത | 30 दिन का रुझान | 30 நாள் போக்கு | 30 రోజుల ధోరణి | اتجاه 30 يومًا | Tendencia de 30 días | Tendance sur 30 jours |
| Payment split | പേയ്മെന്റ് രീതി തിരിച്ചുള്ള കണക്ക് | भुगतान का विभाजन | கட்டண முறைப் பிரிப்பு | చెల్లింపు విభజన | توزيع المدفوعات | Distribución de pagos | Répartition des paiements |
| Best products | കൂടുതൽ വിറ്റ ഉൽപ്പന്നങ്ങൾ | सबसे अधिक बिकने वाले उत्पाद | அதிகம் விற்ற பொருட்கள் | ఎక్కువగా అమ్ముడైన వస్తువులు | المنتجات الأكثر مبيعًا | Productos más vendidos | Produits les plus vendus |
| Best categories | കൂടുതൽ വിറ്റ വിഭാഗങ്ങൾ | सबसे अधिक बिकने वाली श्रेणियाँ | அதிகம் விற்ற பிரிவுகள் | ఎక్కువగా అమ్ముడైన వర్గాలు | الفئات الأكثر مبيعًا | Categorías más vendidas | Catégories les plus vendues |
| Export report | റിപ്പോർട്ട് എക്സ്പോർട്ട് ചെയ്യുക | रिपोर्ट निर्यात करें | அறிக்கையை ஏற்றுமதி செய் | నివేదికను ఎగుమతి చేయి | تصدير التقرير | Exportar informe | Exporter le rapport |

### Scanner (11)

| English | Malayalam (ml) | Hindi (hi) | Tamil (ta) | Telugu (te) | Arabic (ar) | Spanish (es) | French (fr) |
|---|---|---|---|---|---|---|---|
| Scan barcode | ബാർകോഡ് സ്കാൻ ചെയ്യുക | बारकोड स्कैन करें | பார்கோடை ஸ்கேன் செய் | బార్‌కోడ్ స్కాన్ చేయి | مسح الرمز الشريطي | Escanear código de barras | Scanner le code-barres |
| Close scanner | സ്കാനർ അടയ്ക്കുക | स्कैनर बंद करें | ஸ்கேனரை மூடு | స్కానర్ మూసివేయి | إغلاق الماسح | Cerrar escáner | Fermer le scanner |
| Continuous scanning | തുടർച്ചയായ സ്കാനിംഗ് | लगातार स्कैनिंग | தொடர்ச்சியான ஸ்கேனிங் | నిరంతర స్కానింగ్ | المسح المستمر | Escaneo continuo | Scan continu |
| Torch | ഫ്ലാഷ് ലൈറ്റ് | टॉर्च | டார்ச் | టార్చ్ | المصباح | Linterna | Lampe torche |
| Enter barcode manually | ബാർകോഡ് സ്വയം നൽകുക | बारकोड मैन्युअल दर्ज करें | பார்கோடை கைமுறையாக உள்ளிடு | బార్‌కోడ్‌ను చేతితో నమోదు చేయి | أدخل الرمز الشريطي يدويًا | Introducir código manualmente | Saisir le code manuellement |
| Last scan | അവസാന സ്കാൻ | अंतिम स्कैन | கடைசி ஸ்கேன் | చివరి స్కాన్ | آخر مسح | Último escaneo | Dernier scan |
| Unknown barcode | തിരിച്ചറിയാത്ത ബാർകോഡ് | अज्ञात बारकोड | அறியாத பார்கோடு | తెలియని బార్‌కోడ్ | رمز شريطي غير معروف | Código desconocido | Code-barres inconnu |
| Create product | ഉൽപ്പന്നം സൃഷ്ടിക്കുക | उत्पाद बनाएँ | பொருளை உருவாக்கு | వస్తువును సృష్టించు | إنشاء منتج | Crear producto | Créer un produit |
| Link existing | നിലവിലുള്ള ഉൽപ്പന്നവുമായി ബന്ധിപ്പിക്കുക | मौजूदा उत्पाद से जोड़ें | உள்ள பொருளுடன் இணை | ఉన్న వస్తువుతో లింక్ చేయి | ربط بمنتج موجود | Vincular existente | Associer un produit existant |
| Sound after a scan | സ്കാനിന് ശേഷം ശബ്ദം | स्कैन के बाद ध्वनि | ஸ்கேனுக்குப் பின் ஒலி | స్కాన్ తర్వాత శబ్దం | صوت بعد المسح | Sonido tras escanear | Son après un scan |
| Vibration after a scan | സ്കാനിന് ശേഷം വൈബ്രേഷൻ | स्कैन के बाद कंपन | ஸ்கேனுக்குப் பின் அதிர்வு | స్కాన్ తర్వాత వైబ్రేషన్ | اهتزاز بعد المسح | Vibración tras escanear | Vibration après un scan |

### Settings (44)

| English | Malayalam (ml) | Hindi (hi) | Tamil (ta) | Telugu (te) | Arabic (ar) | Spanish (es) | French (fr) |
|---|---|---|---|---|---|---|---|
| Store & branding | കടയും ബ്രാൻഡിംഗും | दुकान और ब्रांडिंग | கடை மற்றும் பிராண்டிங் | దుకాణం మరియు బ్రాండింగ్ | المتجر والهوية البصرية | Tienda e identidad visual | Magasin et identité visuelle |
| Appearance | രൂപഭാവം | दिखावट | தோற்றம் | రూపురేఖలు | المظهر | Apariencia | Apparence |
| Theme | തീം | थीम | தீம் | థీమ్ | السمة | Tema | Thème |
| Light | വെളിച്ചമുള്ള തീം | हल्का | வெளிர் | లైట్ | فاتح | Claro | Clair |
| Dark | ഇരുണ്ട തീം | गहरा | இருண்ட | డార్క్ | داكن | Oscuro | Sombre |
| Follow system | ഫോണിന്റെ തീം പിന്തുടരുക | सिस्टम के अनुसार | சாதன அமைப்பைப் பின்பற்று | సిస్టమ్‌ను అనుసరించు | اتباع النظام | Seguir el sistema | Suivre le système |
| AMOLED black | AMOLED കറുപ്പ് | AMOLED काला | AMOLED கருப்பு | AMOLED నలుపు | أسود AMOLED | Negro AMOLED | Noir AMOLED |
| Accent colour | പ്രധാന നിറം | मुख्य रंग | முதன்மை நிறம் | ప్రధాన రంగు | لون التمييز | Color de acento | Couleur d’accent |
| Billing preferences | ബില്ലിംഗ് മുൻഗണനകൾ | बिलिंग प्राथमिकताएँ | பில்லிங் விருப்பங்கள் | బిల్లింగ్ ప్రాధాన్యతలు | تفضيلات الفوترة | Preferencias de facturación | Préférences de facturation |
| Bill number prefix | ബിൽ നമ്പർ പ്രിഫിക്സ് | बिल नंबर उपसर्ग | பில் எண் முன்னொட்டு | బిల్లు నంబర్ ప్రిఫిక్స్ | بادئة رقم الفاتورة | Prefijo de factura | Préfixe de facture |
| Payments | പേയ്മെന്റുകൾ | भुगतान | கட்டணங்கள் | చెల్లింపులు | المدفوعات | Pagos | Paiements |
| Barcode & scanner | ബാർകോഡും സ്കാനറും | बारकोड और स्कैनर | பார்கோடு மற்றும் ஸ்கேனர் | బార్‌కోడ్ మరియు స్కానర్ | الرموز الشريطية والماسح | Códigos y escáner | Codes-barres et scanner |
| Barcode billing | ബാർകോഡ് ബില്ലിംഗ് | बारकोड बिलिंग | பார்கோடு பில்லிங் | బార్‌కోడ్ బిల్లింగ్ | الفوترة بالرمز الشريطي | Facturación por código de barras | Facturation par code-barres |
| Receipt & printing | രസീതും പ്രിന്റിംഗും | रसीद और प्रिंटिंग | ரசீது மற்றும் அச்சிடுதல் | రసీదు మరియు ముద్రణ | الإيصالات والطباعة | Recibos e impresión | Reçus et impression |
| Receipt templates | രസീത് മാതൃകകൾ | रसीद टेम्पलेट | ரசீது வார்ப்புருக்கள் | రసీదు నమూనాలు | قوالب الإيصالات | Plantillas de recibos | Modèles de reçus |
| Modern | ആധുനികം | आधुनिक | நவீன | ఆధునిక | حديث | Moderno | Moderne |
| Minimal | ലളിതം | सरल | எளிமை | సరళమైన | بسيط | Minimalista | Minimaliste |
| Thermal | തെർമൽ | थर्मल | தெர்மல் | థర్మల్ | حراري | Térmico | Thermique |
| Paper size | പേപ്പർ വലുപ്പം | कागज़ का आकार | காகித அளவு | కాగితం పరిమాణం | حجم الورق | Tamaño del papel | Format du papier |
| Printer | പ്രിന്റർ | प्रिंटर | அச்சுப்பொறி | ప్రింటర్ | الطابعة | Impresora | Imprimante |
| Printer name | പ്രിന്ററിന്റെ പേര് | प्रिंटर का नाम | அச்சுப்பொறியின் பெயர் | ప్రింటర్ పేరు | اسم الطابعة | Nombre de impresora | Nom de l’imprimante |
| Not connected | ബന്ധിപ്പിച്ചിട്ടില്ല | कनेक्ट नहीं है | இணைக்கப்படவில்லை | కనెక్ట్ కాలేదు | غير متصل | No conectada | Non connectée |
| Send test page | ടെസ്റ്റ് പേജ് അയയ്ക്കുക | परीक्षण पृष्ठ भेजें | சோதனைப் பக்கத்தை அனுப்பு | పరీక్ష పేజీ పంపు | إرسال صفحة اختبار | Enviar página de prueba | Envoyer une page de test |
| Show logo on receipts | രസീതിൽ ലോഗോ കാണിക്കുക | रसीद पर लोगो दिखाएँ | ரசீதில் லோகோ காட்டு | రసీదులో లోగో చూపించు | إظهار الشعار على الإيصالات | Mostrar logo en recibos | Afficher le logo sur les reçus |
| Signature | ഒപ്പ് | हस्ताक्षर | கையொப்பம் | సంతకం | التوقيع | Firma | Signature |
| Draw with your finger | വിരൽ കൊണ്ട് വരയ്ക്കുക | उँगली से बनाएँ | விரலால் வரையவும் | వేలితో గీయండి | ارسم بإصبعك | Dibuja con el dedo | Dessinez avec le doigt |
| Sign here | ഇവിടെ ഒപ്പിടുക | यहाँ हस्ताक्षर करें | இங்கு கையொப்பமிடு | ఇక్కడ సంతకం చేయి | وقّع هنا | Firma aquí | Signez ici |
| Show signature | ഒപ്പ് കാണിക്കുക | हस्ताक्षर दिखाएँ | கையொப்பத்தைக் காட்டு | సంతకం చూపించు | إظهار التوقيع | Mostrar firma | Afficher la signature |
| Paid receipts only | അടച്ച രസീതുകളിൽ മാത്രം | केवल भुगतान की गई रसीदें | செலுத்திய ரசீதுகளில் மட்டும் | చెల్లించిన రసీదులకు మాత్రమే | الإيصالات المدفوعة فقط | Solo recibos pagados | Reçus payés uniquement |
| Upload signature image | ഒപ്പിന്റെ ചിത്രം അപ്‌ലോഡ് ചെയ്യുക | हस्ताक्षर की तस्वीर अपलोड करें | கையொப்பப் படத்தைப் பதிவேற்று | సంతకం చిత్రాన్ని అప్‌లోడ్ చేయి | رفع صورة التوقيع | Subir imagen de firma | Importer une image de signature |
| Receipt footer | രസീതിന്റെ അടിക്കുറിപ്പ് | रसीद का पादलेख | ரசீது அடிக்குறிப்பு | రసీదు ఫుటర్ | تذييل الإيصال | Pie del recibo | Pied de page du reçu |
| Language | ഭാഷ | भाषा | மொழி | భాష | اللغة | Idioma | Langue |
| App language | ആപ്പിന്റെ ഭാഷ | ऐप की भाषा | செயலியின் மொழி | యాప్ భాష | لغة التطبيق | Idioma de la aplicación | Langue de l’application |
| Data & storage | ഡാറ്റയും സംഭരണവും | डेटा और स्टोरेज | தரவு மற்றும் சேமிப்பு | డేటా మరియు నిల్వ | البيانات والتخزين | Datos y almacenamiento | Données et stockage |
| Backup & restore | ബാക്കപ്പും പുനഃസ്ഥാപിക്കലും | बैकअप और पुनर्स्थापन | காப்பு மற்றும் மீட்பு | బ్యాకప్ మరియు పునరుద్ధరణ | النسخ الاحتياطي والاستعادة | Copia y restauración | Sauvegarde et restauration |
| Last backup | അവസാന ബാക്കപ്പ് | अंतिम बैकअप | கடைசி காப்புப்பிரதி | చివరి బ్యాకప్ | آخر نسخة احتياطية | Última copia | Dernière sauvegarde |
| Back up now | ഇപ്പോൾ ബാക്കപ്പ് എടുക്കുക | अभी बैकअप लें | இப்போது காப்புப்பிரதி எடு | ఇప్పుడు బ్యాకప్ చేయి | نسخ احتياطي الآن | Crear copia ahora | Sauvegarder maintenant |
| Local file | ലോക്കൽ ഫയൽ | स्थानीय फ़ाइल | உள்ளகக் கோப்பு | స్థానిక ఫైల్ | ملف محلي | Archivo local | Fichier local |
| Merge | ലയിപ്പിക്കുക | मिलाएँ | ஒன்றிணை | విలీనం చేయి | دمج | Combinar | Fusionner |
| Replace | പകരം വയ്ക്കുക | बदलें | மாற்றீடு செய் | భర్తీ చేయి | استبدال | Reemplazar | Remplacer |
| Help | സഹായം | सहायता | உதவி | సహాయం | مساعدة | Ayuda | Aide |
| Tutorials | ഉപയോഗപാഠങ്ങൾ | ट्यूटोरियल | பயிற்சிகள் | ట్యుటోరియల్స్ | الدروس التعليمية | Tutoriales | Tutoriels |
| Quick guide | ദ്രുത മാർഗ്ഗനിർദ്ദേശം | त्वरित मार्गदर्शिका | விரைவு வழிகாட்டி | త్వరిత మార్గదర్శిని | دليل سريع | Guía rápida | Guide rapide |
| Replay | വീണ്ടും കാണുക | फिर देखें | மீண்டும் இயக்கு | మళ్లీ చూడండి | إعادة العرض | Repetir | Rejouer |

### Announcements and updates (19)

| English | Malayalam (ml) | Hindi (hi) | Tamil (ta) | Telugu (te) | Arabic (ar) | Spanish (es) | French (fr) |
|---|---|---|---|---|---|---|---|
| Announcements | അറിയിപ്പുകൾ | घोषणाएँ | அறிவிப்புகள் | ప్రకటనలు | الإعلانات | Anuncios | Annonces |
| Developer announcements | ഡെവലപ്പർ അറിയിപ്പുകൾ | डेवलपर की घोषणाएँ | உருவாக்குநர் அறிவிப்புகள் | డెవలపర్ ప్రకటనలు | إعلانات المطور | Anuncios del desarrollador | Annonces du développeur |
| Mark all as read | എല്ലാം വായിച്ചതായി രേഖപ്പെടുത്തുക | सभी को पढ़ा हुआ चिह्नित करें | அனைத்தையும் படித்ததாகக் குறி | అన్నీ చదివినట్లు గుర్తించు | تحديد الكل كمقروء | Marcar todo como leído | Tout marquer comme lu |
| No announcements | അറിയിപ്പുകളില്ല | कोई घोषणा नहीं | அறிவிப்புகள் இல்லை | ప్రకటనలు లేవు | لا توجد إعلانات | No hay anuncios | Aucune annonce |
| Mark read | വായിച്ചതായി രേഖപ്പെടുത്തുക | पढ़ा हुआ चिह्नित करें | படித்ததாகக் குறி | చదివినట్లు గుర్తించు | تحديد كمقروء | Marcar como leído | Marquer comme lu |
| About URbill | URbill-നെക്കുറിച്ച് | URbill के बारे में | URbill பற்றி | URbill గురించి | حول URbill | Acerca de URbill | À propos d’URbill |
| Developer | ഡെവലപ്പർ | डेवलपर | உருவாக்குநர் | డెవలపర్ | المطور | Desarrollador | Développeur |
| App version | ആപ്പ് പതിപ്പ് | ऐप संस्करण | செயலி பதிப்பு | యాప్ వెర్షన్ | إصدار التطبيق | Versión de la aplicación | Version de l’application |
| Check for update | അപ്ഡേറ്റ് പരിശോധിക്കുക | अपडेट जाँचें | புதுப்பிப்பைச் சரிபார் | అప్‌డేట్ కోసం తనిఖీ చేయి | التحقق من التحديث | Buscar actualización | Rechercher une mise à jour |
| Installed version | ഇൻസ്റ്റാൾ ചെയ്ത പതിപ്പ് | इंस्टॉल किया गया संस्करण | நிறுவிய பதிப்பு | ఇన్‌స్టాల్ చేసిన వెర్షన్ | الإصدار المثبت | Versión instalada | Version installée |
| Update found | അപ്ഡേറ്റ് ലഭ്യമാണ് | अपडेट मिला | புதுப்பிப்பு கிடைத்தது | అప్‌డేట్ దొరికింది | يتوفر تحديث | Actualización encontrada | Mise à jour trouvée |
| Download update | അപ്ഡേറ്റ് ഡൗൺലോഡ് ചെയ്യുക | अपडेट डाउनलोड करें | புதுப்பிப்பைப் பதிவிறக்கு | అప్‌డేట్ డౌన్‌లోడ్ చేయి | تنزيل التحديث | Descargar actualización | Télécharger la mise à jour |
| Install update | അപ്ഡേറ്റ് ഇൻസ്റ്റാൾ ചെയ്യുക | अपडेट इंस्टॉल करें | புதுப்பிப்பை நிறுவு | అప్‌డేట్ ఇన్‌స్టాల్ చేయి | تثبيت التحديث | Instalar actualización | Installer la mise à jour |
| Up to date | ഏറ്റവും പുതിയ പതിപ്പാണ് | नवीनतम संस्करण है | சமீபத்திய பதிப்பில் உள்ளது | తాజా వెర్షన్‌లో ఉంది | محدّث | Está actualizado | À jour |
| No newer version was found. | പുതിയ പതിപ്പ് കണ്ടെത്തിയില്ല. | कोई नया संस्करण नहीं मिला। | புதிய பதிப்பு கிடைக்கவில்லை. | కొత్త వెర్షన్ కనుగొనబడలేదు. | لم يتم العثور على إصدار أحدث. | No se encontró una versión más reciente. | Aucune version plus récente n’a été trouvée. |
| Network unavailable | നെറ്റ്‌വർക്ക് ലഭ്യമല്ല | नेटवर्क उपलब्ध नहीं है | இணைய இணைப்பு இல்லை | నెట్‌వర్క్ అందుబాటులో లేదు | الشبكة غير متاحة | Red no disponible | Réseau indisponible |
| Offline | ഓഫ്‌ലൈൻ | ऑफ़लाइन | ஆஃப்லைன் | ఆఫ్‌లైన్ | غير متصل | Sin conexión | Hors ligne |
| Download | ഡൗൺലോഡ് ചെയ്യുക | डाउनलोड करें | பதிவிறக்கு | డౌన్‌లోడ్ చేయి | تنزيل | Descargar | Télécharger |
| Later | പിന്നീട് | बाद में | பிறகு | తర్వాత | لاحقًا | Más tarde | Plus tard |

### Important messages and validation (existing source) (22)

| English | Malayalam (ml) | Hindi (hi) | Tamil (ta) | Telugu (te) | Arabic (ar) | Spanish (es) | French (fr) |
|---|---|---|---|---|---|---|---|
| Enter a product name | ഉൽപ്പന്നത്തിന്റെ പേര് നൽകുക | उत्पाद का नाम दर्ज करें | பொருளின் பெயரை உள்ளிடு | వస్తువు పేరు నమోదు చేయి | أدخل اسم المنتج | Introduce el nombre del producto | Saisissez le nom du produit |
| Enter a store name | കടയുടെ പേര് നൽകുക | दुकान का नाम दर्ज करें | கடையின் பெயரை உள்ளிடு | దుకాణం పేరు నమోదు చేయి | أدخل اسم المتجر | Introduce el nombre de la tienda | Saisissez le nom du magasin |
| Enter a quantity above 0 | പൂജ്യത്തേക്കാൾ വലിയ അളവ് നൽകുക | शून्य से अधिक मात्रा दर्ज करें | பூஜ்ஜியத்தை விட அதிக அளவை உள்ளிடு | సున్నా కంటే ఎక్కువ పరిమాణాన్ని నమోదు చేయి | أدخل كمية أكبر من الصفر | Introduce una cantidad mayor que cero | Saisissez une quantité supérieure à zéro |
| Use whole numbers for this item | ഈ ഉൽപ്പന്നത്തിന് പൂർണ്ണസംഖ്യകൾ ഉപയോഗിക്കുക | इस उत्पाद के लिए पूर्ण संख्या का उपयोग करें | இந்தப் பொருளுக்கு முழு எண்களைப் பயன்படுத்து | ఈ వస్తువుకు పూర్ణ సంఖ్యలను వాడు | استخدم أعدادًا صحيحة لهذا المنتج | Usa números enteros para este producto | Utilisez des nombres entiers pour ce produit |
| Enter a valid rate | സാധുവായ നിരക്ക് നൽകുക | मान्य दर दर्ज करें | சரியான விலையை உள்ளிடு | చెల్లుబాటు అయ్యే ధరను నమోదు చేయి | أدخل سعرًا صالحًا | Introduce una tarifa válida | Saisissez un tarif valide |
| Enter a discount above 0 | പൂജ്യത്തേക്കാൾ വലിയ വിലക്കുറവ് നൽകുക | शून्य से अधिक छूट दर्ज करें | பூஜ்ஜியத்தை விட அதிக தள்ளுபடியை உள்ளிடு | సున్నా కంటే ఎక్కువ తగ్గింపును నమోదు చేయి | أدخل خصمًا أكبر من الصفر | Introduce un descuento mayor que cero | Saisissez une remise supérieure à zéro |
| Percentage cannot be more than 100 | ശതമാനം 100-ൽ കൂടരുത് | प्रतिशत 100 से अधिक नहीं हो सकता | சதவீதம் 100 ஐ விட அதிகமாக இருக்கக்கூடாது | శాతం 100 కంటే ఎక్కువ ఉండకూడదు | لا يمكن أن تتجاوز النسبة 100 | El porcentaje no puede superar 100 | Le pourcentage ne peut pas dépasser 100 |
| Discount cannot be more than the subtotal | വിലക്കുറവ് ഉപമൊത്തത്തേക്കാൾ കൂടരുത് | छूट उप-योग से अधिक नहीं हो सकती | தள்ளுபடி துணை மொத்தத்தை விட அதிகமாக இருக்கக்கூடாது | తగ్గింపు ఉపమొత్తం కంటే ఎక్కువ ఉండకూడదు | لا يمكن أن يتجاوز الخصم المجموع الفرعي | El descuento no puede superar el subtotal | La remise ne peut pas dépasser le sous-total |
| Amount paid cannot be more than the bill | അടച്ച തുക ബിൽ തുകയേക്കാൾ കൂടരുത് | चुकाई गई राशि बिल से अधिक नहीं हो सकती | செலுத்திய தொகை பில் தொகையை விட அதிகமாக இருக்கக்கூடாது | చెల్లించిన మొత్తం బిల్లు మొత్తాన్ని మించకూడదు | لا يمكن أن يتجاوز المبلغ المدفوع قيمة الفاتورة | El importe pagado no puede superar la factura | Le montant payé ne peut pas dépasser celui de la facture |
| Your bill is empty | നിങ്ങളുടെ ബിൽ ശൂന്യമാണ് | आपका बिल खाली है | உங்கள் பில் காலியாக உள்ளது | మీ బిల్లు ఖాళీగా ఉంది | فاتورتك فارغة | Tu factura está vacía | Votre facture est vide |
| Bill not found | ബിൽ കണ്ടെത്തിയില്ല | बिल नहीं मिला | பில் கிடைக்கவில்லை | బిల్లు కనుగొనబడలేదు | لم يتم العثور على الفاتورة | Factura no encontrada | Facture introuvable |
| It may have been deleted. | അത് ഇല്ലാതാക്കിയിരിക്കാം. | हो सकता है इसे मिटा दिया गया हो। | அது நீக்கப்பட்டிருக்கலாம். | అది తొలగించబడి ఉండవచ్చు. | ربما تم حذفها. | Puede haberse eliminado. | Elle a peut-être été supprimée. |
| Barcode already used | ബാർകോഡ് ഇതിനകം ഉപയോഗിച്ചിട്ടുണ്ട് | बारकोड पहले से इस्तेमाल में है | பார்கோடு ஏற்கெனவே பயன்பாட்டில் உள்ளது | బార్‌కోడ్ ఇప్పటికే ఉపయోగంలో ఉంది | الرمز الشريطي مستخدم بالفعل | Código de barras ya utilizado | Code-barres déjà utilisé |
| Barcodes are text. Leading zeros are kept. | ബാർകോഡുകൾ ടെക്സ്റ്റാണ്. തുടക്കത്തിലെ പൂജ്യങ്ങൾ നിലനിർത്തും. | बारकोड टेक्स्ट हैं। शुरुआती शून्य सुरक्षित रहते हैं। | பார்கோடுகள் உரையாகும். தொடக்க பூஜ்ஜியங்கள் தக்கவைக்கப்படும். | బార్‌కోడ్‌లు టెక్స్ట్. ప్రారంభ సున్నాలు అలాగే ఉంటాయి. | الرموز الشريطية نصوص. تُحفظ الأصفار في البداية. | Los códigos de barras son texto. Se conservan los ceros iniciales. | Les codes-barres sont du texte. Les zéros initiaux sont conservés. |
| Products are kept | ഉൽപ്പന്നങ്ങൾ നിലനിർത്തും | उत्पाद सुरक्षित रहेंगे | பொருட்கள் தக்கவைக்கப்படும் | వస్తువులు అలాగే ఉంటాయి | يتم الاحتفاظ بالمنتجات | Se conservan los productos | Les produits sont conservés |
| No archived bills | ആർക്കൈവ് ചെയ്ത ബില്ലുകളില്ല | कोई आर्काइव किया गया बिल नहीं | காப்பக பில்கள் இல்லை | ఆర్కైవ్ చేసిన బిల్లులు లేవు | لا توجد فواتير مؤرشفة | No hay facturas archivadas | Aucune facture archivée |
| Settlement records the amount. It does not move money. | കടം തീർക്കുമ്പോൾ തുക രേഖപ്പെടുത്തും. പണം കൈമാറില്ല. | निपटान राशि दर्ज करता है। यह पैसे ट्रांसफ़र नहीं करता। | கடன் தீர்வு தொகையைப் பதிவு செய்கிறது. பணம் பரிமாறப்படாது. | అప్పు తీర్చడం మొత్తాన్ని నమోదు చేస్తుంది. డబ్బు బదిలీ చేయదు. | تسجل التسوية المبلغ فقط ولا تحول الأموال. | La liquidación registra el importe. No transfiere dinero. | Le règlement enregistre le montant. Il ne transfère pas d’argent. |
| Printer not connected | പ്രിന്റർ ബന്ധിപ്പിച്ചിട്ടില്ല | प्रिंटर कनेक्ट नहीं है | அச்சுப்பொறி இணைக்கப்படவில்லை | ప్రింటర్ కనెక్ట్ కాలేదు | الطابعة غير متصلة | Impresora no conectada | Imprimante non connectée |
| Signature saved | ഒപ്പ് സംരക്ഷിച്ചു | हस्ताक्षर सहेजा गया | கையொப்பம் சேமிக்கப்பட்டது | సంతకం సేవ్ అయింది | تم حفظ التوقيع | Firma guardada | Signature enregistrée |
| Store details saved | കടയുടെ വിവരങ്ങൾ സംരക്ഷിച്ചു | दुकान का विवरण सहेजा गया | கடை விவரங்கள் சேமிக்கப்பட்டன | దుకాణ వివరాలు సేవ్ అయ్యాయి | تم حفظ بيانات المتجر | Datos de la tienda guardados | Informations du magasin enregistrées |
| Saved on this phone only | ഈ ഫോണിൽ മാത്രം സംരക്ഷിച്ചു | केवल इस फ़ोन पर सहेजा गया | இந்தத் தொலைபேசியில் மட்டும் சேமிக்கப்பட்டது | ఈ ఫోన్‌లో మాత్రమే సేవ్ చేయబడింది | محفوظ على هذا الهاتف فقط | Guardado solo en este teléfono | Enregistré uniquement sur ce téléphone |
| No app can open this link | ഈ ലിങ്ക് തുറക്കാൻ ആപ്പില്ല | इस लिंक को खोलने वाला कोई ऐप नहीं है | இந்த இணைப்பைத் திறக்க செயலி இல்லை | ఈ లింక్ తెరవడానికి యాప్ లేదు | لا يوجد تطبيق لفتح هذا الرابط | Ninguna aplicación puede abrir este enlace | Aucune application ne peut ouvrir ce lien |

### New owner-approved UI labels (not yet in source) (23)

| English | Malayalam (ml) | Hindi (hi) | Tamil (ta) | Telugu (te) | Arabic (ar) | Spanish (es) | French (fr) |
|---|---|---|---|---|---|---|---|
| Clear Demo & Start Fresh | ഡെമോ മായ്ച്ച് പുതുതായി തുടങ്ങുക | डेमो हटाकर नई शुरुआत करें | டெமோவை அழித்து புதிதாகத் தொடங்கு | డెమోను తొలగించి కొత్తగా ప్రారంభించు | مسح العرض التجريبي والبدء من جديد | Borrar demo y empezar de nuevo | Effacer la démo et repartir à zéro |
| Track Stock | സ്റ്റോക്ക് രേഖപ്പെടുത്തുക | स्टॉक ट्रैक करें | இருப்பைக் கண்காணி | స్టాక్‌ను ట్రాక్ చేయి | تتبع المخزون | Controlar existencias | Suivre le stock |
| Available stock | ലഭ്യമായ സ്റ്റോക്ക് | उपलब्ध स्टॉक | கிடைக்கும் இருப்பு | అందుబాటులో ఉన్న స్టాక్ | المخزون المتاح | Existencias disponibles | Stock disponible |
| Add stock | സ്റ്റോക്ക് ചേർക്കുക | स्टॉक जोड़ें | இருப்பைச் சேர் | స్టాక్ జోడించు | إضافة مخزون | Añadir existencias | Ajouter du stock |
| Reduce stock | സ്റ്റോക്ക് കുറയ്ക്കുക | स्टॉक घटाएँ | இருப்பைக் குறை | స్టాక్ తగ్గించు | تقليل المخزون | Reducir existencias | Réduire le stock |
| Out of stock — billing is still allowed. | സ്റ്റോക്ക് ഇല്ല; ബില്ലിംഗ് തുടരാം. | स्टॉक नहीं है; बिलिंग जारी रख सकते हैं। | இருப்பு இல்லை; பில்லிங் செய்யலாம். | స్టాక్ లేదు; బిల్లింగ్ చేయవచ్చు. | المخزون نفد؛ لا تزال الفوترة ممكنة. | Sin existencias; se puede facturar. | Stock épuisé ; la facturation reste possible. |
| Upload Logo | ലോഗോ അപ്‌ലോഡ് ചെയ്യുക | लोगो अपलोड करें | லோகோவைப் பதிவேற்று | లోగోను అప్‌లోడ్ చేయి | رفع الشعار | Subir logotipo | Importer le logo |
| Taxes & Additional Charges | നികുതികളും അധിക ചാർജുകളും | कर और अतिरिक्त शुल्क | வரிகள் மற்றும் கூடுதல் கட்டணங்கள் | పన్నులు మరియు అదనపు ఛార్జీలు | الضرائب والرسوم الإضافية | Impuestos y cargos adicionales | Taxes et frais supplémentaires |
| Add Charge | ചാർജ് ചേർക്കുക | शुल्क जोड़ें | கட்டணத்தைச் சேர் | ఛార్జీ జోడించు | إضافة رسم | Añadir cargo | Ajouter des frais |
| Charge name | ചാർജിന്റെ പേര് | शुल्क का नाम | கட்டணத்தின் பெயர் | ఛార్జీ పేరు | اسم الرسم | Nombre del cargo | Nom des frais |
| Calculation method | കണക്കാക്കുന്ന രീതി | गणना का तरीका | கணக்கிடும் முறை | లెక్కింపు పద్ధతి | طريقة الحساب | Método de cálculo | Méthode de calcul |
| Fixed amount | നിശ്ചിത തുക | निश्चित राशि | நிலையான தொகை | స్థిర మొత్తం | مبلغ ثابت | Importe fijo | Montant fixe |
| Percentage | ശതമാനം | प्रतिशत | சதவீதம் | శాతం | نسبة مئوية | Porcentaje | Pourcentage |
| Manual | സ്വയം നൽകുക | मैन्युअल | கைமுறை | మాన్యువల్ | يدوي | Manual | Manuel |
| Tax registration name | നികുതി രജിസ്ട്രേഷന്റെ പേര് | कर पंजीकरण का नाम | வரி பதிவு பெயர் | పన్ను నమోదు పేరు | اسم التسجيل الضريبي | Nombre del registro fiscal | Nom de l’immatriculation fiscale |
| Tax registration number | നികുതി രജിസ്ട്രേഷൻ നമ്പർ | कर पंजीकरण संख्या | வரி பதிவு எண் | పన్ను నమోదు సంఖ్య | رقم التسجيل الضريبي | Número de registro fiscal | Numéro d’immatriculation fiscale |
| Show tax registration on receipts | രസീതിൽ നികുതി രജിസ്ട്രേഷൻ കാണിക്കുക | रसीद पर कर पंजीकरण दिखाएँ | ரசீதில் வரிப் பதிவைக் காட்டு | రసీదులో పన్ను నమోదును చూపించు | إظهار التسجيل الضريبي على الإيصالات | Mostrar registro fiscal en recibos | Afficher l’immatriculation fiscale sur les reçus |
| System notifications | സിസ്റ്റം അറിയിപ്പുകൾ | सिस्टम सूचनाएँ | சாதன அறிவிப்புகள் | సిస్టమ్ నోటిఫికేషన్‌లు | إشعارات النظام | Notificaciones del sistema | Notifications système |
| Background checks | പശ്ചാത്തല പരിശോധനകൾ | बैकग्राउंड जाँच | பின்னணி சரிபார்ப்பு | బ్యాక్‌గ్రౌండ్ తనిఖీలు | عمليات التحقق في الخلفية | Comprobaciones en segundo plano | Vérifications en arrière-plan |
| Check for new messages | പുതിയ സന്ദേശങ്ങൾ പരിശോധിക്കുക | नए संदेश जाँचें | புதிய செய்திகளைச் சரிபார் | కొత్త సందేశాల కోసం తనిఖీ చేయి | التحقق من الرسائل الجديدة | Buscar mensajes nuevos | Rechercher de nouveaux messages |
| Select multiple | ഒന്നിലധികം തിരഞ്ഞെടുക്കുക | एक से अधिक चुनें | பலவற்றைத் தேர்ந்தெடு | అనేకం ఎంచుకో | تحديد متعدد | Seleccionar varios | Sélection multiple |
| Recently scanned | അടുത്തിടെ സ്കാൻ ചെയ്തവ | हाल में स्कैन किए गए | சமீபத்தில் ஸ்கேன் செய்தவை | ఇటీవల స్కాన్ చేసినవి | تم مسحها مؤخرًا | Escaneados recientemente | Scannés récemment |
| Redo | വീണ്ടും പ്രയോഗിക്കുക | फिर से करें | மீண்டும் செய் | మళ్లీ చేయి | إعادة | Rehacer | Rétablir |
