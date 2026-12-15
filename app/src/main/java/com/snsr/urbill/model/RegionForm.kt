package com.snsr.urbill.model

/** Initial state rules for the compact country and currency form. */
object RegionForm {
    fun defaultDial(countryIso: String, fallback: String): String =
        Countries.of(countryIso)?.dial ?: fallback

    /**
     * True when the saved shop carries an explicit custom calling code: either a manually entered
     * country, or a calling code different from the selected country's own code. Such an override
     * from an older version stays visible and editable instead of being dropped silently.
     */
    fun customDialSelected(countryIso: String, customCountry: String?, callingCode: String?): Boolean {
        val catalogDial = Countries.of(countryIso)?.dial ?: ""
        return customCountry != null || (callingCode != null && callingCode != catalogDial)
    }

    /** True when a currency is not one of the bundled definitions, so its fields stay visible. */
    fun customCurrencySelected(currency: Currency): Boolean =
        Currencies.all.none {
            it.code == currency.code && it.symbol == currency.symbol && it.decimals == currency.decimals
        }
}
