package com.alad.app.core.text

/** Prompt guidance for Arabic output dialects. Model adherence is not guaranteed. */
object DialectInstructions {
    fun arabic(code: String): String = when (code.trim().lowercase()) {
        "iraqi" -> "Use natural Iraqi Arabic (العراقيّة) as spoken in Iraq. Use authentic Iraqi vocabulary and expressions; do not use Egyptian, Levantine, Gulf, or Modern Standard Arabic unless a technical term requires it."
        "msa", "fusha", "formal" -> "Use clear Modern Standard Arabic (العربية الفصحى), without colloquial dialect."
        "egyptian" -> "Use natural Egyptian Arabic (المصرية), not other dialects."
        "levantine" -> "Use natural Levantine Arabic (الشامية), not Egyptian or Gulf dialect."
        "gulf" -> "Use natural Gulf Arabic (الخليجية), not Egyptian or Levantine dialect."
        "saudi" -> "Use natural Saudi Arabic (السعودية), not other dialects."
        "kuwaiti" -> "Use natural Kuwaiti Arabic (الكويتية)."
        "emirati" -> "Use natural Emirati Arabic (الإماراتية)."
        "yemeni" -> "Use natural Yemeni Arabic (اليمنية)."
        "moroccan" -> "Use natural Moroccan Darija (الدارجة المغربية)."
        "algerian" -> "Use natural Algerian Darija (الدارجة الجزائرية)."
        "tunisian" -> "Use natural Tunisian Arabic (التونسية)."
        "libyan" -> "Use natural Libyan Arabic (الليبية)."
        "sudanese" -> "Use natural Sudanese Arabic (السودانية)."
        "syrian" -> "Use natural Syrian Arabic (السورية)."
        "lebanese" -> "Use natural Lebanese Arabic (اللبنانية)."
        "palestinian" -> "Use natural Palestinian Arabic (الفلسطينية)."
        "jordanian" -> "Use natural Jordanian Arabic (الأردنية)."
        "najdi" -> "Use natural Najdi Saudi Arabic (النجدية)."
        "hijazi" -> "Use natural Hijazi Saudi Arabic (الحجازية)."
        "bahraini" -> "Use natural Bahraini Arabic (البحرينية)."
        "qatari" -> "Use natural Qatari Arabic (القطرية)."
        "omani" -> "Use natural Omani Arabic (العمانية)."
        "hassaniya" -> "Use natural Hassaniya Arabic (الحسانية)."
        "mauritanian" -> "Use natural Mauritanian Hassaniya Arabic (الحسانية الموريتانية)."
        "maghrebi" -> "Use natural Maghrebi Arabic (المغاربية) appropriate to the selected region."
        "chadian" -> "Use natural Chadian Arabic (العربية التشادية)."
        else -> "Use clear Modern Standard Arabic (العربية الفصحى) unless the user selects a dialect."
    }
}
