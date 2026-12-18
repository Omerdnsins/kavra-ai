package com.kavra.app

import android.app.AlertDialog
import android.content.Context

object FormulaLibrary {
    private val categories = arrayOf(
        "📐 Matematik & Geometri",
        "⚡ Fizik Formülleri",
        "🧪 Kimya & Mol Kuralları",
        "🧬 Biyoloji Özet Notlar",
        "🇬🇧 İngilizce Zamanlar (Tenses)"
    )

    private val contents = arrayOf(
        "• Üslü Sayılar: a^m × a^n = a^(m+n) | (a^m)^n = a^(m×n)\n" +
        "• Köklü Sayılar: √(a × b) = √a × √b | √(a²) = |a|\n" +
        "• Özdeşlikler: (a+b)² = a² + 2ab + b² | a² - b² = (a-b)(a+b)\n" +
        "• Üçgen Alanı: (Taban × Yükseklik) / 2\n" +
        "• Pisagor Teoremi: a² + b² = c²\n" +
        "• Daire: Çevre = 2πr | Alan = πr²",

        "• Sabit Hızlı Hareket: Yol (x) = Hız (v) × Zaman (t)\n" +
        "• Dinamik (Newton): Net Kuvvet (F) = Kütle (m) × İvme (a)\n" +
        "• Özkütle: d = m / V (Kütle / Hacim)\n" +
        "• Basınç (Katı): P = G / S | Sıvı Basıncı: P = h × d × g\n" +
        "• Ohm Yasası: V = I × R (Gerilim = Akım × Direnç)\n" +
        "• Kinetik Enerji: Ek = 1/2 × m × v² | Potansiyel: Ep = m × g × h",

        "• Mol Sayısı: n = m / MA (Kütle / Mol Kütlesi)\n" +
        "• Avogadro Sayısı: 1 mol = 6,02 × 10²³ tanecik\n" +
        "• Normal Koşullarda (NŞA): 1 mol gaz = 22,4 Litre hacim kaplar\n" +
        "• Molarite: M = n / V (Mol / Litre)\n" +
        "• Kütlece Yüzde Derişim: %C = (m_çözünen / m_çözelti) × 100",

        "• Mitokondri: Hücrenin enerji (ATP) santralidir (Oksijenli solunum)\n" +
        "• Ribozom: Tüm canlılarda ortak bulunan protein sentezi organelidir\n" +
        "• Kloroplast: Bitkilerde fotosentez ile besin ve oksijen üretir\n" +
        "• Mitoz Bölünme: 2n -> 2n (Kromozom sayısı sabit, kalıtsal çeşitlilik yok)\n" +
        "• Mayoz Bölünme: 2n -> n (Üreme hücreleri oluşur, crossing-over vardır)",

        "• Simple Present (Geniş Zaman): I/You/We/They + V1 | He/She/It + V1-s\n" +
        "• Present Continuous (Şimdiki Zaman): am/is/are + V-ing\n" +
        "• Simple Past (Geçmiş Zaman): Düzenli fiil + -ed | Düzensiz V2\n" +
        "• Future Tense (Gelecek Zaman): will + V1 veya am/is/are going to + V1\n" +
        "• Present Perfect: have/has + V3 (Etkisi süren geçmiş eylemler)"
    )

    fun show(c: Context) {
        AlertDialog.Builder(c)
            .setTitle("📚 Çevrimdışı Formül & Kavram Cep Kitabı")
            .setItems(categories) { _, which ->
                AlertDialog.Builder(c)
                    .setTitle(categories[which])
                    .setMessage(contents[which])
                    .setPositiveButton("Tamam", null)
                    .show()
            }
            .setNegativeButton("Kapat", null)
            .show()
    }
}
