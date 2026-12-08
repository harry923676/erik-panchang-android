package com.example.domain.devotional

enum class DevotionalCategory(val label: String) {
    ALL("All"),
    AARTI("Aarti"),
    CHALISA("Chalisa"),
    MANTRA("Mantra")
}

data class DevotionalText(
    val id: String,
    val title: String,
    val deity: String,
    val category: DevotionalCategory,
    val subtitle: String,
    val recommendedJapa: Int,
    val verses: List<String>,
    val meaning: String
)

object DevotionalCatalog {
    val ITEMS: List<DevotionalText> = listOf(
        DevotionalText(
            id = "ganesh_aarti",
            title = "Jai Ganesh Deva Aarti",
            deity = "Lord Ganesha",
            category = DevotionalCategory.AARTI,
            subtitle = "Invocation for auspicious beginnings",
            recommendedJapa = 1,
            verses = listOf(
                "Jai Ganesh, Jai Ganesh, Jai Ganesh Deva,\nMata Jaki Parvati, Pita Mahadeva.",
                "Ekdant Dayavant, Char Bhuja Dhari,\nMathe Par Tilak Sohe, Muse Ki Savari.",
                "Paan Chadhe, Phool Chadhe, Aur Chadhe Mewa,\nLadduan Ka Bhog Lage, Sant Kare Seva.",
                "Andhan Ko Aankh Det, Kodhin Ko Kaya,\nBaanjhan Ko Putra Det, Nirdhan Ko Maya.",
                "Soor Shyam Sharan Aaye, Safal Kije Seva,\nMata Jaki Parvati, Pita Mahadeva."
            ),
            meaning = "Glory to Lord Ganesha, son of Parvati and Mahadeva, the compassionate four-armed Lord who removes obstacles and blesses devotees with wisdom and abundance."
        ),
        DevotionalText(
            id = "hanuman_chalisa",
            title = "Shri Hanuman Chalisa",
            deity = "Lord Hanuman",
            category = DevotionalCategory.CHALISA,
            subtitle = "40 sacred verses of devotion & strength",
            recommendedJapa = 1,
            verses = listOf(
                "Doha:\nShri Guru Charan Saroj Raj, Nij Man Mukur Sudhari,\nBaranau Raghubar Bimal Jasu, Jo Dayaku Phal Chari.\nBuddhiheen Tanu Janike, Sumirau Pavan Kumar,\nBal Buddhi Vidya Dehu Mohi, Harahu Kalesh Vikar.",
                "Chaupai:\nJai Hanuman Gyan Gun Sagar,\nJai Kapis Tihun Lok Ujagar.\nRam Doot Atulit Bal Dhama,\nAnjani Putra Pavan Sut Nama.",
                "Mahabir Bikram Bajrangi,\nKumati Nivar Sumati Ke Sangi.\nKanchan Baran Biraj Subesa,\nKanan Kundal Kunchit Kesa.",
                "Hath Bajra Aur Dhwaja Birajai,\nKaandhe Moonj Janeu Sajai.\nShankar Suvan Kesari Nandan,\nTej Pratap Maha Jag Bandan.",
                "Vidyavan Guni Ati Chatur,\nRam Kaj Karibe Ko Aatur.\nPrabhu Charitra Sunibe Ko Rasiya,\nRam Lakhan Sita Man Basiya.",
                "Sankat Te Hanuman Chhudavai,\nMan Kram Vachan Dhyan Jo Lavai.\nSab Par Ram Tapasvi Raja,\nTin Ke Kaj Sakal Tum Saja.",
                "Aur Manorath Jo Koi Lavai,\nSoi Amit Jeevan Phal Pavai.\nCharon Jug Partap Tumhara,\nHai Parsiddh Jagat Ujiyara.",
                "Asht Siddhi Nau Nidhi Ke Data,\nAs Bar Deen Janki Mata.\nRam Rasayan Tumhare Pasa,\nSada Raho Raghupati Ke Dasa.",
                "Bhoot Pishach Nikat Nahi Aavai,\nMahabir Jab Naam Sunavai.\nNasai Rog Harai Sab Peera,\nJapat Nirantar Hanumat Beera.",
                "Doha:\nPavan Tanay Sankat Haran, Mangal Murati Roop,\nRam Lakhan Sita Sahit, Hriday Basahu Sur Bhoop."
            ),
            meaning = "Composed by Goswami Tulsidas, the Hanuman Chalisa invokes fearless strength, clarity of intellect, and steadfast devotion to Lord Rama."
        ),
        DevotionalText(
            id = "gayatri_mantra",
            title = "Maha Gayatri Mantra",
            deity = "Goddess Gayatri / Savitar",
            category = DevotionalCategory.MANTRA,
            subtitle = "Vedic illumination of the intellect",
            recommendedJapa = 108,
            verses = listOf(
                "Om Bhur Bhuvah Svah,\nTat Savitur Varenyam,\nBhargo Devasya Dhimahi,\nDhiyo Yo Nah Prachodayat."
            ),
            meaning = "We meditate upon the radiant spiritual splendor of the supreme divine light (Savitar); may that supreme brilliance inspire and illuminate our intellect."
        ),
        DevotionalText(
            id = "mahamrityunjaya_mantra",
            title = "Mahamrityunjaya Mantra",
            deity = "Lord Shiva",
            category = DevotionalCategory.MANTRA,
            subtitle = "Vedic mantra for healing & longevity",
            recommendedJapa = 108,
            verses = listOf(
                "Om Tryambakam Yajamahe,\nSugandhim Pushtivardhanam,\nUrvarukamiva Bandhanan,\nMrityor Mukshiya Maamritat."
            ),
            meaning = "We worship the three-eyed Lord Shiva, who is fragrant and nourishes all beings. May He liberate us from fear and bondage into immortality, just as a ripe fruit effortlessly frees itself from the vine."
        ),
        DevotionalText(
            id = "om_jai_jagdish",
            title = "Om Jai Jagdish Hare",
            deity = "Lord Vishnu",
            category = DevotionalCategory.AARTI,
            subtitle = "Universal evening worship hymn",
            recommendedJapa = 1,
            verses = listOf(
                "Om Jai Jagdish Hare, Swami Jai Jagdish Hare,\nBhakt Janon Ke Sankat, Kshan Mein Door Kare.",
                "Jo Dhyave Phal Pave, Dukh Binase Man Ka,\nSukh Sampatti Ghar Aave, Kasht Mite Tan Ka.",
                "Maat Pita Tum Mere, Sharan Gahun Kiski,\nTum Bin Aur Na Dooja, Aas Karun Jiski.",
                "Tum Pooran Paramatma, Tum Antaryami,\nParbrahm Parameshwar, Tum Sab Ke Swami.",
                "Tan Man Dhan Sab Hai Tera, Swami Sab Kuch Hai Tera,\nTera Tujhko Arpan, Kya Lage Mera."
            ),
            meaning = "A beloved hymn surrendering mind, heart, and actions to the all-pervading Lord of the Universe, seeking peace, protection, and gratitude."
        ),
        DevotionalText(
            id = "shiv_aarti",
            title = "Om Jai Shiv Omkara",
            deity = "Lord Shiva",
            category = DevotionalCategory.AARTI,
            subtitle = "Sacred Aarti for Mondays & Pradosh",
            recommendedJapa = 1,
            verses = listOf(
                "Om Jai Shiv Omkara, Swami Har Shiv Omkara,\nBrahma Vishnu Sadashiv, Ardhangi Dhara.",
                "Ekanan Chaturanan, Panchanan Raje,\nHansanan Garudasan, Vrishavahan Saje.",
                "Do Bhuj Char Chaturbhuj, Dashbhuj Ati Sohe,\nTrigun Roop Nirakhte, Tribhuvan Jan Mohe.",
                "Akshmala Vanmala, Mundmala Dhari,\nChandan Mrigmad Sohe, Bhale Shashidhari.",
                "Trigun Swamiji Ki Aarti, Jo Koi Nar Gave,\nKahat Shivanand Swami, Manvanchhit Phal Pave."
            ),
            meaning = "Salutation to Lord Shiva as the primordial sound Om, uniting creation, preservation, and transformation in serene balance."
        ),
        DevotionalText(
            id = "lakshmi_aarti",
            title = "Om Jai Lakshmi Mata",
            deity = "Goddess Lakshmi",
            category = DevotionalCategory.AARTI,
            subtitle = "Friday & Diwali prosperity Aarti",
            recommendedJapa = 1,
            verses = listOf(
                "Om Jai Lakshmi Mata, Maiya Jai Lakshmi Mata,\nTumko Nishidin Sevat, Har Vishnu Vidhata.",
                "Uma Rama Brahmani, Tum Hi Jag Mata,\nSurya Chandrama Dhyavat, Narad Rishi Gata.",
                "Durga Roop Niranjani, Sukh Sampatti Data,\nJo Koi Tumko Dhyavat, Riddhi Siddhi Dhan Pata.",
                "Subh Gun Mandir Sundar, Kshirodadhi Jata,\nRatna Chaturdash Tum Bin, Koi Nahi Pata.",
                "Mahalakshmi Ji Ki Aarti, Jo Koi Jan Gata,\nUr Anand Samata, Paap Utar Jata."
            ),
            meaning = "Praise to Goddess Mahalakshmi, bestower of auspicious grace, harmony, spiritual wealth, and abundance."
        ),
        DevotionalText(
            id = "surya_mantra",
            title = "Surya Arghya & Beej Mantra",
            deity = "Lord Surya",
            category = DevotionalCategory.MANTRA,
            subtitle = "Morning sunrise chant for vitality",
            recommendedJapa = 21,
            verses = listOf(
                "Om Hraam Hreem Hraum Sah Suryaya Namah.",
                "Aadi Dev Namastubhyam, Praseed Mama Bhaskara,\nDivakara Namastubhyam, Prabhakara Namostute."
            ),
            meaning = "Salutations to the primordial radiant Sun, source of light, health, clarity, and rhythm of time."
        ),
        DevotionalText(
            id = "durga_chalisa",
            title = "Shri Durga Chalisa (Core)",
            deity = "Goddess Durga",
            category = DevotionalCategory.CHALISA,
            subtitle = "Sacred Navratri invocation of Shakti",
            recommendedJapa = 1,
            verses = listOf(
                "Namo Namo Durge Sukh Karani,\nNamo Namo Ambe Dukh Harani.\nNirankar Hai Jyoti Tumhari,\nTihun Lok Phaili Ujiyari.",
                "Shashi Lalat Mukh Maha Vishala,\nNetra Lal Bhrikuti Vikrala.\nRoop Matu Ko Adhik Suhave,\nDarash Karat Jan Ati Sukh Pave.",
                "Tum Sansar Shakti Laya Kina,\nPalan Hetu Anna Dhan Dina.\nAnnapurna Hui Jag Pala,\nTum Hi Aadi Sundari Bala.",
                "Jo Nar Dhyave Tumko Maiya,\nBhav Sagar Se Paar Lagaiya.\nSharanagat Raksha Karu Mata,\nSab Sukh Sampatti Ki Tum Data."
            ),
            meaning = "Devotional praise to Mother Durga, the compassionate cosmic energy who protects devotees and dispels darkness."
        ),
        DevotionalText(
            id = "shanti_mantra",
            title = "Sarve Bhavantu Sukhinah",
            deity = "Universal Peace",
            category = DevotionalCategory.MANTRA,
            subtitle = "Vedic benediction for global harmony",
            recommendedJapa = 11,
            verses = listOf(
                "Om Sarve Bhavantu Sukhinah,\nSarve Santu Niramayah,\nSarve Bhadrani Pashyantu,\nMa Kashchid Duhkhabhag Bhavet.\nOm Shantih Shantih Shantih."
            ),
            meaning = "May all beings be happy; may all be free from illness; may all behold what is auspicious; may no one suffer sorrow. Peace, peace, peace."
        )
    )
}
