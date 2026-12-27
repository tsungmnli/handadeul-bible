package com.tsungmn.handadeulbible.core.database

import com.tsungmn.handadeulbible.db.content.ContentDatabase

/**
 * 다국어 샘플 콘텐츠 멱등 시더 (Phase 2.1)
 * - ko, mn, en, zh-Hans 4개 언어 확장 구조를 실제 데이터로 검증
 * - Phase 7(출애굽기 25:10~11 언약궤 3D 시각화 메타) 및 재귀 형태소 사전(хэлбэржээгүй, 혼돈하다) 포함
 */
object SampleContentSeeder {
    const val META_SEED_VERSION = "seed_version"
    const val CURRENT_SEED_VERSION = "3"

    fun seedIfNeeded(database: ContentDatabase) {
        val queries = database.contentSchemaQueries
        val currentVersion = queries.selectMeta(META_SEED_VERSION).executeAsOneOrNull()
        if (currentVersion == CURRENT_SEED_VERSION) return

        database.transaction {
            seedLanguages(database)
            seedTranslations(database)
            seedBooksAndNames(database)
            seedVerses(database)
            seedBookIntroductions(database)
            seedAppendix(database)
            seedDictionary(database)
            seedVisualMedia(database)
            queries.upsertMeta(META_SEED_VERSION, CURRENT_SEED_VERSION)
        }
    }

    private fun seedLanguages(database: ContentDatabase) {
        val q = database.contentSchemaQueries
        q.upsertLanguage("ko", "한국어", "HANGUL", "CHOSEONG", 0L, "noto_serif_kr")
        q.upsertLanguage("mn", "Монгол хэл", "CYRILLIC", "ALPHABET", 0L, "noto_serif")
        q.upsertLanguage("en", "English", "LATIN", "ALPHABET", 0L, "noto_serif")
        q.upsertLanguage("zh-Hans", "简体中文", "HAN", "PINYIN", 0L, "noto_serif_sc")
    }

    private fun seedTranslations(database: ContentDatabase) {
        val q = database.contentSchemaQueries
        // 한국어 (Korean)
        q.upsertTranslation("ko_krv", "ko", "개역개정", "개역", "Sample seed", 1L, 1L, null)
        q.upsertTranslation("ko_krv_old", "ko", "개역한글", "한글", "Public Domain", 1L, 1L, null)
        q.upsertTranslation("ko_rnksv", "ko", "새번역", "새번", "Sample seed", 1L, 1L, null)
        // 몽골어 (Mongolian)
        q.upsertTranslation("mn_mbs", "mn", "Ариун Библи (MBS)", "MBS", "Sample seed", 1L, 1L, null)
        q.upsertTranslation("mn_2004", "mn", "Ариун Библи (2004)", "2004", "Sample seed", 1L, 1L, null)
        // 영어 (English)
        q.upsertTranslation("en_web", "en", "World English Bible", "WEB", "Public Domain", 1L, 1L, null)
        q.upsertTranslation("en_kjv", "en", "King James Version", "KJV", "Public Domain", 1L, 1L, null)
        q.upsertTranslation("en_asv", "en", "American Standard Version", "ASV", "Public Domain", 0L, 1L, null)
        // 중국어 간체 (Chinese Simplified)
        q.upsertTranslation("zh_cuv_s", "zh-Hans", "和合本 (简体)", "CUV", "Public Domain", 1L, 1L, null)
        q.upsertTranslation("zh_cuv_p", "zh-Hans", "和合本 (拼音)", "CUV-P", "Public Domain", 0L, 1L, null)
    }

    private fun seedBooksAndNames(database: ContentDatabase) {
        val q = database.contentSchemaQueries
        CanonicalBibleCatalog.books.forEach { b ->
            val id = b.id.toLong()
            q.upsertBook(id, b.testament, b.chapters.toLong())
            q.upsertBookName(id, "ko", b.koFull, b.koShort, b.koSort)
            q.upsertBookName(id, "mn", b.mnFull, b.mnShort, b.mnSort)
            q.upsertBookName(id, "en", b.enFull, b.enShort, b.enSort)
            q.upsertBookName(id, "zh-Hans", b.zhFull, b.zhShort, b.zhSort)
        }
    }

    private fun seedVerses(database: ContentDatabase) {
        val q = database.contentSchemaQueries

        // Genesis 1:1-5 (Korean - 개역개정)
        q.upsertVerse("ko_krv", 1L, 1L, 1L, "태초에 하나님이 천지를 창조하시니라")
        q.upsertVerse("ko_krv", 1L, 1L, 2L, "땅이 혼돈하고 공허하며 흑암이 깊음 위에 있고 하나님의 영은 수면 위에 운행하시니라")
        q.upsertVerse("ko_krv", 1L, 1L, 3L, "하나님이 이르시되 빛이 있으라 하시니 빛이 있었고")
        q.upsertVerse("ko_krv", 1L, 1L, 4L, "빛이 하나님이 보시기에 좋았더라 하나님이 빛과 어둠을 나누사")
        q.upsertVerse("ko_krv", 1L, 1L, 5L, "하나님이 빛을 낮이라 부르시고 어둠을 밤이라 부르시니라 저녁이 되고 아침이 되니 이는 첫째 날이니라")

        // Genesis 1:1-5 (Korean - 개역한글)
        q.upsertVerse("ko_krv_old", 1L, 1L, 1L, "태초에 하나님이 천지를 창조하시니라")
        q.upsertVerse("ko_krv_old", 1L, 1L, 2L, "땅이 혼돈하고 공허하며 흑암이 깊음 위에 있고 하나님의 신은 수면에 운행하시니라")
        q.upsertVerse("ko_krv_old", 1L, 1L, 3L, "하나님이 가라사대 빛이 있으라 하시매 빛이 있었고")
        q.upsertVerse("ko_krv_old", 1L, 1L, 4L, "그 빛이 하나님의 보시기에 좋았더라 하나님이 빛과 어두움을 나누사")
        q.upsertVerse("ko_krv_old", 1L, 1L, 5L, "빛을 낮이라 칭하시고 어두움을 밤이라 칭하시니라 저녁이 되며 아침이 되니 이는 첫째 날이니라")

        // Genesis 1:1-5 (Korean - 새번역)
        q.upsertVerse("ko_rnksv", 1L, 1L, 1L, "태초에 하나님이 천지를 창조하셨다.")
        q.upsertVerse("ko_rnksv", 1L, 1L, 2L, "땅이 혼돈하고 공허하며, 어둠이 깊음 위에 있고, 하나님의 영은 물 위에 움직이고 계셨다.")
        q.upsertVerse("ko_rnksv", 1L, 1L, 3L, "하나님이 말씀하시기를 \"빛이 생겨라\" 하시니, 빛이 생겼다.")
        q.upsertVerse("ko_rnksv", 1L, 1L, 4L, "그 빛이 하나님 보시기에 좋았다. 하나님이 빛과 어둠을 나누셔서,")
        q.upsertVerse("ko_rnksv", 1L, 1L, 5L, "빛을 낮이라고 하시고, 어둠을 밤이라고 하셨다. 저녁이 되고 아침이 되니, 하루가 지났다.")

        // Genesis 1:1-5 (Mongolian - MBS)
        q.upsertVerse("mn_mbs", 1L, 1L, 1L, "Эхэнд Бурхан тэнгэр ба газрыг бүтээжээ.")
        q.upsertVerse("mn_mbs", 1L, 1L, 2L, "Газар нь хэлбэржээгүй, хоосон төдийгүй оёоргүй гүний гадаргууд харанхуй бүрхэж, Бурханы Сүнс усны мандал дээгүүр элин хальж байлаа.")
        q.upsertVerse("mn_mbs", 1L, 1L, 3L, "Тэгэхэд Бурхан —Гэрэл бий болтугай! гэж айлдсанд гэрэл бий болов.")
        q.upsertVerse("mn_mbs", 1L, 1L, 4L, "Гэрэл сайн болсныг Бурхан харж, Бурхан гэрлийг харанхуйгаас салгажээ.")
        q.upsertVerse("mn_mbs", 1L, 1L, 5L, "Бурхан гэрлийг өдөр гэж нэрлээд, харанхуйг шөнө гэж нэрлэлээ. Үдэш болоод, өглөө болсон нь анхны өдөр.")

        // Genesis 1:1-5 (Mongolian - 2004)
        q.upsertVerse("mn_2004", 1L, 1L, 1L, "Эхэнд Бурхан тэнгэр газрыг бүтээсэн.")
        q.upsertVerse("mn_2004", 1L, 1L, 2L, "Газар нь дүрсгүй, хоосон байсан бөгөөд гүний мандал дээгүүр харанхуй бүрхэн, Бурханы Сүнс усны дээгүүр хөвж байлаа.")
        q.upsertVerse("mn_2004", 1L, 1L, 3L, "Бурхан: \"Гэрэл бий болтугай\" гэхэд гэрэл бий боллоо.")
        q.upsertVerse("mn_2004", 1L, 1L, 4L, "Гэрэл сайхан болсныг Бурхан үзэж, гэрлийг харанхуйгаас тусгаарлалаа.")
        q.upsertVerse("mn_2004", 1L, 1L, 5L, "Бурхан гэрлийг өдөр гэж, харанхуйг шөнө гэж нэрлэв. Орой болж, өглөө болсон нь нэгдэх өдөр.")

        // Genesis 1:1-5 (English - WEB)
        q.upsertVerse("en_web", 1L, 1L, 1L, "In the beginning, God created the heavens and the earth.")
        q.upsertVerse("en_web", 1L, 1L, 2L, "The earth was formless and empty. Darkness was on the surface of the deep and God's Spirit was hovering over the surface of the waters.")
        q.upsertVerse("en_web", 1L, 1L, 3L, "God said, \"Let there be light,\" and there was light.")
        q.upsertVerse("en_web", 1L, 1L, 4L, "God saw the light, and saw that it was good. God divided the light from the darkness.")
        q.upsertVerse("en_web", 1L, 1L, 5L, "God called the light \"day\", and the darkness he called \"night\". There was evening and there was morning, the first day.")

        // Genesis 1:1-5 (English - KJV)
        q.upsertVerse("en_kjv", 1L, 1L, 1L, "In the beginning God created the heaven and the earth.")
        q.upsertVerse("en_kjv", 1L, 1L, 2L, "And the earth was without form, and void; and darkness was upon the face of the deep. And the Spirit of God moved upon the face of the waters.")
        q.upsertVerse("en_kjv", 1L, 1L, 3L, "And God said, Let there be light: and there was light.")
        q.upsertVerse("en_kjv", 1L, 1L, 4L, "And God saw the light, that it was good: and God divided the light from the darkness.")
        q.upsertVerse("en_kjv", 1L, 1L, 5L, "And God called the light Day, and the darkness he called Night. And the evening and the morning were the first day.")

        // Genesis 1:1-5 (English - ASV)
        q.upsertVerse("en_asv", 1L, 1L, 1L, "In the beginning God created the heavens and the earth.")
        q.upsertVerse("en_asv", 1L, 1L, 2L, "And the earth was waste and void; and darkness was upon the face of the deep: and the Spirit of God moved upon the face of the waters.")
        q.upsertVerse("en_asv", 1L, 1L, 3L, "And God said, Let there be light: and there was light.")
        q.upsertVerse("en_asv", 1L, 1L, 4L, "And God saw the light, that it was good: and God divided the light from the darkness.")
        q.upsertVerse("en_asv", 1L, 1L, 5L, "And God called the light Day, and the darkness he called Night. And there was evening and there was morning, one day.")

        // Genesis 1:1-5 (Chinese Simplified - CUV)
        q.upsertVerse("zh_cuv_s", 1L, 1L, 1L, "起初，神创造天地。")
        q.upsertVerse("zh_cuv_s", 1L, 1L, 2L, "地是空虚混沌，渊面黑暗；神的灵运行在水面上。")
        q.upsertVerse("zh_cuv_s", 1L, 1L, 3L, "神说：“要有光”，就有了光。")
        q.upsertVerse("zh_cuv_s", 1L, 1L, 4L, "神看光是好的，就把光暗分开了。")
        q.upsertVerse("zh_cuv_s", 1L, 1L, 5L, "神称光为“昼”，称暗为“夜”。有晚上，有早晨，这是头一日。")

        // Genesis 1:1-5 (Chinese Simplified with Pinyin - CUV-P)
        q.upsertVerse("zh_cuv_p", 1L, 1L, 1L, "Qǐchū, Shén chuàngzào tiāndì. (起初，神创造天地。)")
        q.upsertVerse("zh_cuv_p", 1L, 1L, 2L, "Dì shì kōngxū hùndùn, yuānmiàn hēi'àn; Shén de líng yùnxíng zài shuǐmiàn shàng.")
        q.upsertVerse("zh_cuv_p", 1L, 1L, 3L, "Shén shuō: \"Yào yǒu guāng\", jiù yǒule guāng.")
        q.upsertVerse("zh_cuv_p", 1L, 1L, 4L, "Shén kàn guāng shì hǎo de, jiù bǎ guāng àn fēnkāile.")
        q.upsertVerse("zh_cuv_p", 1L, 1L, 5L, "Shén chēng guāng wéi \"zhòu\", chēng àn wéi \"yè\". Yǒu wǎnshàng, yǒu zǎochén, zhè shì tóu yī rì.")

        // Exodus 25:10-11 (Ark of the Covenant — Phase 7 3D anchor)
        q.upsertVerse("ko_krv", 2L, 25L, 10L, "그들은 조각목으로 궤를 짜되 길이는 두 규빗 반, 너비는 한 규빗 반, 높이는 한 규빗 반이 되게 하고")
        q.upsertVerse("ko_krv", 2L, 25L, 11L, "너는 순금으로 그것을 싸되 그 안팎을 싸고 위쪽 가장자리로 돌아가며 금 테를 두르고")
        q.upsertVerse("ko_krv_old", 2L, 25L, 10L, "그들은 조각목으로 궤를 짓되 장이 이 규빗 반, 광이 일 규빗 반, 고가 일 규빗 반이 되게 하고")
        q.upsertVerse("ko_rnksv", 2L, 25L, 10L, "그들은 아카시아 나무로 궤를 짜되, 길이는 두 자 반, 너비는 한 자 반, 높이는 한 자 반이 되게 하여라.")
        q.upsertVerse("mn_mbs", 2L, 25L, 10L, "Тэд хуайс модоор хоёр тохой хагас урт, нэг тохой хагас өргөн, нэг тохой хагас өндөртэй авдар хийг.")
        q.upsertVerse("mn_2004", 2L, 25L, 10L, "Тэд хуайс модоор урт нь хоёр тохой хагас, өргөн нь нэг тохой хагас, өндөр нь нэг тохой хагас авдар хийг.")
        q.upsertVerse("en_web", 2L, 25L, 10L, "They shall make an ark of acacia wood. Its length shall be two and a half cubits, its width a cubit and a half, and a cubit and a half its height.")
        q.upsertVerse("en_kjv", 2L, 25L, 10L, "And they shall make an ark of shittim wood: two cubits and a half shall be the length thereof, and a cubit and a half the breadth thereof, and a cubit and a half the height thereof.")
        q.upsertVerse("en_asv", 2L, 25L, 10L, "And they shall make an ark of acacia wood: two cubits and a half shall be the length thereof, and a cubit and a half the breadth thereof, and a cubit and a half the height thereof.")
        q.upsertVerse("zh_cuv_s", 2L, 25L, 10L, "要用皂荚木做一柜，长二肘半，宽一肘半，高一肘半。")
        q.upsertVerse("zh_cuv_p", 2L, 25L, 10L, "Yào yòng zàojiámù zuò yī guì, cháng èr zhǒu bàn, kuān yī zhǒu bàn, gāo yī zhǒu bàn.")

        // Proverbs 16:9 (오늘의 말씀)
        q.upsertVerse("ko_krv", 20L, 16L, 9L, "사람이 마음으로 자기의 길을 계획할지라도 그 걸음을 인도하는 자는 여호와시니라")
        q.upsertVerse("ko_krv_old", 20L, 16L, 9L, "사람이 마음으로 자기의 길을 계획할지라도 그 걸음을 인도하는 자는 여호와시니라")
        q.upsertVerse("ko_rnksv", 20L, 16L, 9L, "사람이 마음으로 자기의 앞길을 계획하지만, 그 발걸음을 인도하시는 분은 주님이시다.")
        q.upsertVerse("mn_mbs", 20L, 16L, 9L, "Хүн зүрхэндээ өөрийн замыг төлөвлөвч, Түүний алхмыг ЭЗЭН чиглүүлдэг.")
        q.upsertVerse("mn_2004", 20L, 16L, 9L, "Хүн сэтгэлдээ өөрийн замыг төлөвлөдөг ч алхмыг нь ЭЗЭН удирддаг.")
        q.upsertVerse("en_web", 20L, 16L, 9L, "A man's heart plans his course, but Yahweh directs his steps.")
        q.upsertVerse("en_kjv", 20L, 16L, 9L, "A man's heart deviseth his way: but the LORD directeth his steps.")
        q.upsertVerse("en_asv", 20L, 16L, 9L, "A man's heart deviseth his way; But Jehovah directeth his steps.")
        q.upsertVerse("zh_cuv_s", 20L, 16L, 9L, "人心筹算自己的道路；惟耶和华指引他的脚步。")
        q.upsertVerse("zh_cuv_p", 20L, 16L, 9L, "Rénxīn chóusuàn zìjǐ de dàolù; wéi Yēhéhuá zhǐyǐn tā de jiǎobù.")

        // Ecclesiastes 1:1-3
        q.upsertVerse("ko_krv", 21L, 1L, 1L, "다윗의 아들 예루살렘 왕 전도자의 말씀이라")
        q.upsertVerse("ko_krv", 21L, 1L, 2L, "전도자가 이르되 헛되고 헛되며 헛되고 헛되니 모든 것이 헛되도다")
        q.upsertVerse("ko_krv", 21L, 1L, 3L, "해 아래에서 수고하는 모든 수고가 사람에게 무엇이 유익한가")
    }

    private fun seedBookIntroductions(database: ContentDatabase) {
        val q = database.contentSchemaQueries
        q.upsertBookIntroduction(
            book_id = 21L,
            language_code = "ko",
            title = "전도서 이해하기",
            sections_json = """[{"heading":"생의 의미를 밝히는 책","paragraphs":["인간은 자신의 노력으로 값진 삶을 살 수 있으리라 기대하며 다양한 시도를 하지만 스스로 삶의 의미를 찾고 완성할 능력이 없으며, 이를 위한 모든 노력은 헛되다는 것을 밝히는 책이다.","전도서는 하나님과 인간의 근원적인 관계 회복을 통해서만 참된 인생의 가치와 의미를 찾을 수 있음을 보여준다."]}]""",
        )
        q.upsertBookIntroduction(
            book_id = 21L,
            language_code = "mn",
            title = "Номлогчийн үгсийг ойлгох",
            sections_json = """[{"heading":"Амьдралын утга учрыг нээх ном","paragraphs":["Энэхүү ном нь хүн зөвхөн өөрийн хүчээр бус, Бурхантай харилцах харилцаагаараа жинхэнэ утга учрыг олдог болохыг харуулдаг."]}]""",
        )
    }

    private fun seedAppendix(database: ContentDatabase) {
        val q = database.contentSchemaQueries
        q.upsertAppendixEntry(
            slug = "apostles_creed",
            language_code = "ko",
            category = "CREED",
            title = "사도신경",
            body = "전능하사 천지를 만드신 하나님 아버지를 내가 믿사오며 그 외아들 우리 주 예수 그리스도를 믿사오니 이는 성령으로 잉태하사 동정녀 마리아에게 나시고 본디오 빌라도에게 고난을 받으사 십자가에 못 박혀 죽으시고 장사한 지 사흘 만에 죽은 자 가운데서 다시 살아나시며 하늘에 오르사 전능하신 하나님 우편에 앉아 계시다가 저리로서 산 자와 죽은 자를 심판하러 오시리라 성령을 믿사오며 거룩한 공회와 성도가 서로 교통하는 것과 죄를 사하여 주시는 것과 몸이 다시 사는 것과 영원히 사는 것을 믿사옵나이다 아멘",
            sort_order = 1L,
        )
        q.upsertAppendixEntry(
            slug = "lords_prayer",
            language_code = "ko",
            category = "PRAYER",
            title = "주기도문",
            body = "하늘에 계신 우리 아버지여 이름이 거룩히 여김을 받으시오며 나라가 임하시오며 뜻이 하늘에서 이루어진 것 같이 땅에서도 이루어지이다 오늘 우리에게 일용할 양식을 주시옵고 우리가 우리에게 죄 지은 자를 사하여 준 것 같이 우리 죄를 사하여 주시옵고 우리를 시험에 들게 하지 마시옵고 다만 악에서 구하시옵소서 나라와 권세와 영광이 아버지께 영원히 있사옵나이다 아멘",
            sort_order = 2L,
        )
        q.upsertAppendixEntry(
            slug = "ten_commandments",
            language_code = "ko",
            category = "LAW",
            title = "십계명",
            body = "제1계명 너는 나 외에는 다른 신들을 네게 두지 말라\n제2계명 너를 위하여 새긴 우상을 만들지 말라\n제3계명 너는 네 하나님 여호와의 이름을 망령되게 부르지 말라\n제4계명 안식일을 기억하여 거룩하게 지키라\n제5계명 네 부모를 공경하라\n제6계명 살인하지 말라\n제7계명 간음하지 말라\n제8계명 도둑질하지 말라\n제9계명 네 이웃에 대하여 거짓 증거하지 말라\n제10계명 네 이웃의 집을 탐내지 말라",
            sort_order = 3L,
        )
        q.upsertAppendixEntry(
            slug = "responsive_reading",
            language_code = "ko",
            category = "RESPONSIVE",
            title = "교독문",
            body = "인도자: 여호와는 나의 목자시니 내게 부족함이 없으리로다\n회중: 그가 나를 푸른 풀밭에 누이시며 쉴 만한 물 가로 인도하시는도다",
            sort_order = 4L,
        )
    }

    private fun seedDictionary(database: ContentDatabase) {
        val q = database.contentSchemaQueries
        // Mongolian -> Korean morpheme example from 한다들성경-db-design.fig
        q.upsertDictionaryEntry("mn_ko:хэлбэржээгүй", "mn", "ko", "хэлбэржээгүй", "헤쓰베르줴뀌", "형태를 갖추지 않은, 만들어지지 않은, 아직 형태가 완전히 갖춰지지 않은 상태", "CURATED", 0L)
        q.upsertDictionaryEntry("mn_ko:хэлбэр", "mn", "ko", "хэлбэр", "헤쓰베르", "형태, 모양", "CURATED", 0L)
        q.upsertDictionaryEntry("mn_ko:-жээгүй", "mn", "ko", "-жээгүй", "줴뀌", "~되지 않은, ~되지 못한", "CURATED", 0L)
        q.upsertDictionaryMorpheme("mn_ko:хэлбэржээгүй", "mn_ko:хэлбэр", 0L, "STEM")
        q.upsertDictionaryMorpheme("mn_ko:хэлбэржээгүй", "mn_ko:-жээгүй", 1L, "SUFFIX")

        // Korean -> Mongolian morpheme example
        q.upsertDictionaryEntry("ko_mn:혼돈하다", "ko", "mn", "혼돈하다", "hondonhada", "хэлбэржээгүй", "CURATED", 0L)
        q.upsertDictionaryEntry("ko_mn:혼돈", "ko", "mn", "혼돈", "hondon", "эмх замбараагүй байдал", "CURATED", 0L)
        q.upsertDictionaryEntry("ko_mn:-하다", "ko", "mn", "-하다", "hada", "үйл үгийн дагавар", "CURATED", 0L)
        q.upsertDictionaryMorpheme("ko_mn:혼돈하다", "ko_mn:혼돈", 0L, "STEM")
        q.upsertDictionaryMorpheme("ko_mn:혼돈하다", "ko_mn:-하다", 1L, "SUFFIX")
    }

    private fun seedVisualMedia(database: ContentDatabase) {
        database.contentSchemaQueries.upsertVerseMediaAttachment(
            id = "ex_25_tabernacle_ark",
            book_id = 2L,
            chapter = 25L,
            verse_start = 10L,
            verse_end = 11L,
            media_type = "MODEL_3D",
            title_i18n_json = """{"ko":"언약궤 3D 구조","mn":"Гэрээний авдар","en":"Ark of the Covenant","zh-Hans":"约柜三维结构"}""",
            description_i18n_json = """{"ko":"조각목과 순금으로 만든 언약궤의 규빗 크기와 재료 설명"}""",
            asset_url = "placeholder://models/ark_of_the_covenant.glb",
            thumbnail_url = null,
            dimensions_meta_json = """{"unit":"cubit","cubitToCm":45.7,"length":2.5,"width":1.5,"height":1.5,"materials":["acacia_wood","pure_gold"]}""",
            sort_order = 0L,
        )
    }
}
