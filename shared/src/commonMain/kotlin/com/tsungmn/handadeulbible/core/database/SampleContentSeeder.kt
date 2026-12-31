package com.tsungmn.handadeulbible.core.database

import com.tsungmn.handadeulbible.db.content.ContentDatabase

/**
 * 다국어 샘플 콘텐츠 멱등 시더 (Phase 2.1 / 3.3+)
 * - ko, en, ja, zh-Hans, zh-Hant, mn 6개 언어 확장 구조를 실제 데이터로 검증
 * - Phase 7(출애굽기 25:10~11 언약궤 3D 시각화 메타) 및 재귀 형태소 사전(хэлбэржээгүй, 혼돈하다) 포함
 */
object SampleContentSeeder {
    const val META_SEED_VERSION = "seed_version"
    const val META_BUNDLED_CONTENT_VERSION = "bundled_content_version"
    const val CURRENT_SEED_VERSION = "10"

    fun seedIfNeeded(database: ContentDatabase) {
        val queries = database.contentSchemaQueries
        val currentVersion = queries.selectMeta(META_SEED_VERSION).executeAsOneOrNull()
        if (currentVersion == CURRENT_SEED_VERSION) return
        val hasBundledContent = queries.selectMeta(META_BUNDLED_CONTENT_VERSION).executeAsOneOrNull() != null

        database.transaction {
            seedLanguages(database)
            if (hasBundledContent) {
                seedTranslationsIfMissing(database)
            } else {
                seedTranslations(database)
            }
            seedBooksAndNames(database)
            if (!hasBundledContent) {
                seedVerses(database)
            }
            seedBookIntroductions(database)
            seedAppendix(database)
            seedHymns(database)
            seedDictionary(database)
            seedVisualMedia(database)
            queries.upsertMeta(META_SEED_VERSION, CURRENT_SEED_VERSION)
        }
    }

    private fun seedLanguages(database: ContentDatabase) {
        val q = database.contentSchemaQueries
        q.upsertLanguage("ko", "한국어", "HANGUL", "CHOSEONG", 0L, "noto_serif_kr")
        q.upsertLanguage("en", "English", "LATIN", "ALPHABET", 0L, "noto_serif")
        q.upsertLanguage("ja", "日本語", "CJK", "KANA", 0L, "noto_serif_jp")
        q.upsertLanguage("zh-Hant", "繁體中文", "HAN", "PINYIN", 0L, "noto_serif_tc")
        q.upsertLanguage("zh-Hans", "简体中文", "HAN", "PINYIN", 0L, "noto_serif_sc")
        q.upsertLanguage("mn", "Монгол хэл", "CYRILLIC", "ALPHABET", 0L, "noto_serif")
    }

    private fun seedTranslationsIfMissing(database: ContentDatabase) {
        val q = database.contentSchemaQueries
        // Keep bundled DB's is_bundled flag and user's downloaded_at intact.
        q.insertTranslationIfMissing("ko_krv", "ko", "개역개정", "개역", "Sample seed", 0L, 1L, null)
        q.insertTranslationIfMissing("ko_krv_old", "ko", "개역한글", "한글", "Public Domain", 0L, 1L, null)
        q.insertTranslationIfMissing("ko_rnksv", "ko", "새번역", "새번", "Sample seed", 0L, 1L, null)
        q.insertTranslationIfMissing("en_web", "en", "World English Bible", "WEB", "Public Domain", 0L, 1L, null)
        q.insertTranslationIfMissing("en_kjv", "en", "King James Version", "KJV", "Public Domain", 0L, 1L, null)
        q.insertTranslationIfMissing("en_asv", "en", "American Standard Version", "ASV", "Public Domain", 0L, 1L, null)
        q.insertTranslationIfMissing("ja_kougo", "ja", "口語訳", "口語", "Public Domain", 0L, 1L, null)
        q.insertTranslationIfMissing("zh_cuv_t", "zh-Hant", "和合本 (繁體)", "和繁", "Public Domain", 0L, 1L, null)
        q.insertTranslationIfMissing("zh_cuv_s", "zh-Hans", "和合本 (简体)", "CUV", "Public Domain", 0L, 1L, null)
        q.insertTranslationIfMissing("zh_cuv_p", "zh-Hans", "和合本 (拼音)", "CUV-P", "Public Domain", 0L, 1L, null)
        q.insertTranslationIfMissing("mn_mbs", "mn", "Ариун Библи (MBS)", "MBS", "Sample seed", 0L, 1L, null)
        q.insertTranslationIfMissing("mn_2004", "mn", "Ариун Библи (2004)", "2004", "Sample seed", 0L, 1L, null)
    }

    private fun seedTranslations(database: ContentDatabase) {
        val q = database.contentSchemaQueries
        // 한국어 (Korean)
        q.upsertTranslation("ko_krv", "ko", "개역개정", "개역", "Sample seed", 1L, 1L, null)
        q.upsertTranslation("ko_krv_old", "ko", "개역한글", "한글", "Public Domain", 1L, 1L, null)
        q.upsertTranslation("ko_rnksv", "ko", "새번역", "새번", "Sample seed", 1L, 1L, null)
        // 영어 (English)
        q.upsertTranslation("en_web", "en", "World English Bible", "WEB", "Public Domain", 1L, 1L, null)
        q.upsertTranslation("en_kjv", "en", "King James Version", "KJV", "Public Domain", 1L, 1L, null)
        q.upsertTranslation("en_asv", "en", "American Standard Version", "ASV", "Public Domain", 0L, 1L, null)
        // 일본어 (Japanese)
        q.upsertTranslation("ja_kougo", "ja", "口語訳", "口語", "Public Domain", 1L, 1L, null)
        // 중국어 번체 (Chinese Traditional)
        q.upsertTranslation("zh_cuv_t", "zh-Hant", "和合本 (繁體)", "和繁", "Public Domain", 1L, 1L, null)
        // 중국어 간체 (Chinese Simplified)
        q.upsertTranslation("zh_cuv_s", "zh-Hans", "和合本 (简体)", "CUV", "Public Domain", 1L, 1L, null)
        q.upsertTranslation("zh_cuv_p", "zh-Hans", "和合本 (拼音)", "CUV-P", "Public Domain", 0L, 1L, null)
        // 몽골어 (Mongolian)
        q.upsertTranslation("mn_mbs", "mn", "Ариун Библи (MBS)", "MBS", "Sample seed", 1L, 1L, null)
        q.upsertTranslation("mn_2004", "mn", "Ариун Библи (2004)", "2004", "Sample seed", 1L, 1L, null)
    }

    private fun seedBooksAndNames(database: ContentDatabase) {
        val q = database.contentSchemaQueries
        CanonicalBibleCatalog.books.forEach { b ->
            val id = b.id.toLong()
            q.upsertBook(id, b.testament, b.chapters.toLong())
            q.upsertBookName(id, "ko", b.koFull, b.koShort, b.koSort)
            q.upsertBookName(id, "en", b.enFull, b.enShort, b.enSort)
            q.upsertBookName(id, "ja", b.jaFull, b.jaShort, b.jaSort)
            q.upsertBookName(id, "zh-Hans", b.zhFull, b.zhShort, b.zhSort)
            q.upsertBookName(id, "zh-Hant", b.zhHantFull, b.zhHantShort, b.zhHantSort)
            q.upsertBookName(id, "mn", b.mnFull, b.mnShort, b.mnSort)
        }
    }

    private fun seedVerses(database: ContentDatabase) {
        val q = database.contentSchemaQueries

        // Genesis 1:1-5 (Korean - 개역개정)
        q.insertVerseIfMissing("ko_krv", 1L, 1L, 1L, "태초에 하나님이 천지를 창조하시니라")
        q.insertVerseIfMissing("ko_krv", 1L, 1L, 2L, "땅이 혼돈하고 공허하며 흑암이 깊음 위에 있고 하나님의 영은 수면 위에 운행하시니라")
        q.insertVerseIfMissing("ko_krv", 1L, 1L, 3L, "하나님이 이르시되 빛이 있으라 하시니 빛이 있었고")
        q.insertVerseIfMissing("ko_krv", 1L, 1L, 4L, "빛이 하나님이 보시기에 좋았더라 하나님이 빛과 어둠을 나누사")
        q.insertVerseIfMissing("ko_krv", 1L, 1L, 5L, "하나님이 빛을 낮이라 부르시고 어둠을 밤이라 부르시니라 저녁이 되고 아침이 되니 이는 첫째 날이니라")

        // Genesis 1:1-5 (Korean - 개역한글)
        q.insertVerseIfMissing("ko_krv_old", 1L, 1L, 1L, "태초에 하나님이 천지를 창조하시니라")
        q.insertVerseIfMissing("ko_krv_old", 1L, 1L, 2L, "땅이 혼돈하고 공허하며 흑암이 깊음 위에 있고 하나님의 신은 수면에 운행하시니라")
        q.insertVerseIfMissing("ko_krv_old", 1L, 1L, 3L, "하나님이 가라사대 빛이 있으라 하시매 빛이 있었고")
        q.insertVerseIfMissing("ko_krv_old", 1L, 1L, 4L, "그 빛이 하나님의 보시기에 좋았더라 하나님이 빛과 어두움을 나누사")
        q.insertVerseIfMissing("ko_krv_old", 1L, 1L, 5L, "빛을 낮이라 칭하시고 어두움을 밤이라 칭하시니라 저녁이 되며 아침이 되니 이는 첫째 날이니라")

        // Genesis 1:1-5 (Korean - 새번역)
        q.insertVerseIfMissing("ko_rnksv", 1L, 1L, 1L, "태초에 하나님이 천지를 창조하셨다.")
        q.insertVerseIfMissing("ko_rnksv", 1L, 1L, 2L, "땅이 혼돈하고 공허하며, 어둠이 깊음 위에 있고, 하나님의 영은 물 위에 움직이고 계셨다.")
        q.insertVerseIfMissing("ko_rnksv", 1L, 1L, 3L, "하나님이 말씀하시기를 \"빛이 생겨라\" 하시니, 빛이 생겼다.")
        q.insertVerseIfMissing("ko_rnksv", 1L, 1L, 4L, "그 빛이 하나님 보시기에 좋았다. 하나님이 빛과 어둠을 나누셔서,")
        q.insertVerseIfMissing("ko_rnksv", 1L, 1L, 5L, "빛을 낮이라고 하시고, 어둠을 밤이라고 하셨다. 저녁이 되고 아침이 되니, 하루가 지났다.")

        // Genesis 1:1-5 (Mongolian - MBS)
        q.insertVerseIfMissing("mn_mbs", 1L, 1L, 1L, "Эхэнд Бурхан тэнгэр ба газрыг бүтээжээ.")
        q.insertVerseIfMissing("mn_mbs", 1L, 1L, 2L, "Газар нь хэлбэржээгүй, хоосон төдийгүй оёоргүй гүний гадаргууд харанхуй бүрхэж, Бурханы Сүнс усны мандал дээгүүр элин хальж байлаа.")
        q.insertVerseIfMissing("mn_mbs", 1L, 1L, 3L, "Тэгэхэд Бурхан —Гэрэл бий болтугай! гэж айлдсанд гэрэл бий болов.")
        q.insertVerseIfMissing("mn_mbs", 1L, 1L, 4L, "Гэрэл сайн болсныг Бурхан харж, Бурхан гэрлийг харанхуйгаас салгажээ.")
        q.insertVerseIfMissing("mn_mbs", 1L, 1L, 5L, "Бурхан гэрлийг өдөр гэж нэрлээд, харанхуйг шөнө гэж нэрлэлээ. Үдэш болоод, өглөө болсон нь анхны өдөр.")

        // Genesis 1:1-5 (Mongolian - 2004)
        q.insertVerseIfMissing("mn_2004", 1L, 1L, 1L, "Эхэнд Бурхан тэнгэр газрыг бүтээсэн.")
        q.insertVerseIfMissing("mn_2004", 1L, 1L, 2L, "Газар нь дүрсгүй, хоосон байсан бөгөөд гүний мандал дээгүүр харанхуй бүрхэн, Бурханы Сүнс усны дээгүүр хөвж байлаа.")
        q.insertVerseIfMissing("mn_2004", 1L, 1L, 3L, "Бурхан: \"Гэрэл бий болтугай\" гэхэд гэрэл бий боллоо.")
        q.insertVerseIfMissing("mn_2004", 1L, 1L, 4L, "Гэрэл сайхан болсныг Бурхан үзэж, гэрлийг харанхуйгаас тусгаарлалаа.")
        q.insertVerseIfMissing("mn_2004", 1L, 1L, 5L, "Бурхан гэрлийг өдөр гэж, харанхуйг шөнө гэж нэрлэв. Орой болж, өглөө болсон нь нэгдэх өдөр.")

        // Genesis 1:1-5 (English - WEB)
        q.insertVerseIfMissing("en_web", 1L, 1L, 1L, "In the beginning, God created the heavens and the earth.")
        q.insertVerseIfMissing("en_web", 1L, 1L, 2L, "The earth was formless and empty. Darkness was on the surface of the deep and God's Spirit was hovering over the surface of the waters.")
        q.insertVerseIfMissing("en_web", 1L, 1L, 3L, "God said, \"Let there be light,\" and there was light.")
        q.insertVerseIfMissing("en_web", 1L, 1L, 4L, "God saw the light, and saw that it was good. God divided the light from the darkness.")
        q.insertVerseIfMissing("en_web", 1L, 1L, 5L, "God called the light \"day\", and the darkness he called \"night\". There was evening and there was morning, the first day.")

        // Genesis 1:1-5 (English - KJV)
        q.insertVerseIfMissing("en_kjv", 1L, 1L, 1L, "In the beginning God created the heaven and the earth.")
        q.insertVerseIfMissing("en_kjv", 1L, 1L, 2L, "And the earth was without form, and void; and darkness was upon the face of the deep. And the Spirit of God moved upon the face of the waters.")
        q.insertVerseIfMissing("en_kjv", 1L, 1L, 3L, "And God said, Let there be light: and there was light.")
        q.insertVerseIfMissing("en_kjv", 1L, 1L, 4L, "And God saw the light, that it was good: and God divided the light from the darkness.")
        q.insertVerseIfMissing("en_kjv", 1L, 1L, 5L, "And God called the light Day, and the darkness he called Night. And the evening and the morning were the first day.")

        // Genesis 1:1-5 (English - ASV)
        q.insertVerseIfMissing("en_asv", 1L, 1L, 1L, "In the beginning God created the heavens and the earth.")
        q.insertVerseIfMissing("en_asv", 1L, 1L, 2L, "And the earth was waste and void; and darkness was upon the face of the deep: and the Spirit of God moved upon the face of the waters.")
        q.insertVerseIfMissing("en_asv", 1L, 1L, 3L, "And God said, Let there be light: and there was light.")
        q.insertVerseIfMissing("en_asv", 1L, 1L, 4L, "And God saw the light, that it was good: and God divided the light from the darkness.")
        q.insertVerseIfMissing("en_asv", 1L, 1L, 5L, "And God called the light Day, and the darkness he called Night. And there was evening and there was morning, one day.")

        // Genesis 1:1-5 (Chinese Simplified - CUV)
        q.insertVerseIfMissing("zh_cuv_s", 1L, 1L, 1L, "起初，神创造天地。")
        q.insertVerseIfMissing("zh_cuv_s", 1L, 1L, 2L, "地是空虚混沌，渊面黑暗；神的灵运行在水面上。")
        q.insertVerseIfMissing("zh_cuv_s", 1L, 1L, 3L, "神说：“要有光”，就有了光。")
        q.insertVerseIfMissing("zh_cuv_s", 1L, 1L, 4L, "神看光是好的，就把光暗分开了。")
        q.insertVerseIfMissing("zh_cuv_s", 1L, 1L, 5L, "神称光为“昼”，称暗为“夜”。有晚上，有早晨，这是头一日。")

        // Genesis 1:1-5 (Chinese Simplified with Pinyin - CUV-P)
        q.insertVerseIfMissing("zh_cuv_p", 1L, 1L, 1L, "Qǐchū, Shén chuàngzào tiāndì. (起初，神创造天地。)")
        q.insertVerseIfMissing("zh_cuv_p", 1L, 1L, 2L, "Dì shì kōngxū hùndùn, yuānmiàn hēi'àn; Shén de líng yùnxíng zài shuǐmiàn shàng.")
        q.insertVerseIfMissing("zh_cuv_p", 1L, 1L, 3L, "Shén shuō: \"Yào yǒu guāng\", jiù yǒule guāng.")
        q.insertVerseIfMissing("zh_cuv_p", 1L, 1L, 4L, "Shén kàn guāng shì hǎo de, jiù bǎ guāng àn fēnkāile.")
        q.insertVerseIfMissing("zh_cuv_p", 1L, 1L, 5L, "Shén chēng guāng wéi \"zhòu\", chēng àn wéi \"yè\". Yǒu wǎnshàng, yǒu zǎochén, zhè shì tóu yī rì.")

        // Genesis 1:1-5 (Japanese - 口語訳, Public Domain)
        q.insertVerseIfMissing("ja_kougo", 1L, 1L, 1L, "はじめに神は天と地とを創造された。")
        q.insertVerseIfMissing("ja_kougo", 1L, 1L, 2L, "地は形なく、むなしく、やみが淵のおもてにあり、神の霊が水のおもてをおおっていた。")
        q.insertVerseIfMissing("ja_kougo", 1L, 1L, 3L, "神は「光あれ」と言われた。すると光があった。")
        q.insertVerseIfMissing("ja_kougo", 1L, 1L, 4L, "神はその光を見て、良しとされた。神はその光とやみとを分けられた。")
        q.insertVerseIfMissing("ja_kougo", 1L, 1L, 5L, "神は光を昼と名づけ、やみを夜と名づけられた。夕となり、また朝となった。第一日である。")

        // Genesis 1:1-5 (Chinese Traditional - 和合本 繁體, Public Domain)
        q.insertVerseIfMissing("zh_cuv_t", 1L, 1L, 1L, "起初，神創造天地。")
        q.insertVerseIfMissing("zh_cuv_t", 1L, 1L, 2L, "地是空虛混沌，淵面黑暗；神的靈運行在水面上。")
        q.insertVerseIfMissing("zh_cuv_t", 1L, 1L, 3L, "神說：「要有光」，就有了光。")
        q.insertVerseIfMissing("zh_cuv_t", 1L, 1L, 4L, "神看光是好的，就把光暗分開了。")
        q.insertVerseIfMissing("zh_cuv_t", 1L, 1L, 5L, "神稱光為「晝」，稱暗為「夜」。有晚上，有早晨，這是頭一日。")

        // Exodus 25:10-11 (Ark of the Covenant — Phase 7 3D anchor)
        q.insertVerseIfMissing("ko_krv", 2L, 25L, 10L, "그들은 조각목으로 궤를 짜되 길이는 두 규빗 반, 너비는 한 규빗 반, 높이는 한 규빗 반이 되게 하고")
        q.insertVerseIfMissing("ko_krv", 2L, 25L, 11L, "너는 순금으로 그것을 싸되 그 안팎을 싸고 위쪽 가장자리로 돌아가며 금 테를 두르고")
        q.insertVerseIfMissing("ko_krv_old", 2L, 25L, 10L, "그들은 조각목으로 궤를 짓되 장이 이 규빗 반, 광이 일 규빗 반, 고가 일 규빗 반이 되게 하고")
        q.insertVerseIfMissing("ko_rnksv", 2L, 25L, 10L, "그들은 아카시아 나무로 궤를 짜되, 길이는 두 자 반, 너비는 한 자 반, 높이는 한 자 반이 되게 하여라.")
        q.insertVerseIfMissing("mn_mbs", 2L, 25L, 10L, "Тэд хуайс модоор хоёр тохой хагас урт, нэг тохой хагас өргөн, нэг тохой хагас өндөртэй авдар хийг.")
        q.insertVerseIfMissing("mn_2004", 2L, 25L, 10L, "Тэд хуайс модоор урт нь хоёр тохой хагас, өргөн нь нэг тохой хагас, өндөр нь нэг тохой хагас авдар хийг.")
        q.insertVerseIfMissing("en_web", 2L, 25L, 10L, "They shall make an ark of acacia wood. Its length shall be two and a half cubits, its width a cubit and a half, and a cubit and a half its height.")
        q.insertVerseIfMissing("en_kjv", 2L, 25L, 10L, "And they shall make an ark of shittim wood: two cubits and a half shall be the length thereof, and a cubit and a half the breadth thereof, and a cubit and a half the height thereof.")
        q.insertVerseIfMissing("en_asv", 2L, 25L, 10L, "And they shall make an ark of acacia wood: two cubits and a half shall be the length thereof, and a cubit and a half the breadth thereof, and a cubit and a half the height thereof.")
        q.insertVerseIfMissing("zh_cuv_s", 2L, 25L, 10L, "要用皂荚木做一柜，长二肘半，宽一肘半，高一肘半。")
        q.insertVerseIfMissing("zh_cuv_p", 2L, 25L, 10L, "Yào yòng zàojiámù zuò yī guì, cháng èr zhǒu bàn, kuān yī zhǒu bàn, gāo yī zhǒu bàn.")
        q.insertVerseIfMissing("ja_kougo", 2L, 25L, 10L, "彼らはまたアカシヤ材で箱を造らなければならない。その長さは二キュビト半、幅は一キュビト半、高さは一キュビト半。")
        q.insertVerseIfMissing("zh_cuv_t", 2L, 25L, 10L, "要用皂莢木做一櫃，長二肘半，寬一肘半，高一肘半。")

        // Proverbs 16:9 (오늘의 말씀)
        q.insertVerseIfMissing("ko_krv", 20L, 16L, 9L, "사람이 마음으로 자기의 길을 계획할지라도 그 걸음을 인도하는 자는 여호와시니라")
        q.insertVerseIfMissing("ko_krv_old", 20L, 16L, 9L, "사람이 마음으로 자기의 길을 계획할지라도 그 걸음을 인도하는 자는 여호와시니라")
        q.insertVerseIfMissing("ko_rnksv", 20L, 16L, 9L, "사람이 마음으로 자기의 앞길을 계획하지만, 그 발걸음을 인도하시는 분은 주님이시다.")
        q.insertVerseIfMissing("mn_mbs", 20L, 16L, 9L, "Хүн зүрхэндээ өөрийн замыг төлөвлөвч, Түүний алхмыг ЭЗЭН чиглүүлдэг.")
        q.insertVerseIfMissing("mn_2004", 20L, 16L, 9L, "Хүн сэтгэлдээ өөрийн замыг төлөвлөдөг ч алхмыг нь ЭЗЭН удирддаг.")
        q.insertVerseIfMissing("en_web", 20L, 16L, 9L, "A man's heart plans his course, but Yahweh directs his steps.")
        q.insertVerseIfMissing("en_kjv", 20L, 16L, 9L, "A man's heart deviseth his way: but the LORD directeth his steps.")
        q.insertVerseIfMissing("en_asv", 20L, 16L, 9L, "A man's heart deviseth his way; But Jehovah directeth his steps.")
        q.insertVerseIfMissing("zh_cuv_s", 20L, 16L, 9L, "人心筹算自己的道路；惟耶和华指引他的脚步。")
        q.insertVerseIfMissing("zh_cuv_p", 20L, 16L, 9L, "Rénxīn chóusuàn zìjǐ de dàolù; wéi Yēhéhuá zhǐyǐn tā de jiǎobù.")
        q.insertVerseIfMissing("ja_kougo", 20L, 16L, 9L, "人は心に自分の道を考え計る、しかし、その歩みを導く者は主である。")
        q.insertVerseIfMissing("zh_cuv_t", 20L, 16L, 9L, "人心籌算自己的道路；惟耶和華指引他的腳步。")

        // Ecclesiastes 1:1-3
        q.insertVerseIfMissing("ko_krv", 21L, 1L, 1L, "다윗의 아들 예루살렘 왕 전도자의 말씀이라")
        q.insertVerseIfMissing("ko_krv", 21L, 1L, 2L, "전도자가 이르되 헛되고 헛되며 헛되고 헛되니 모든 것이 헛되도다")
        q.insertVerseIfMissing("ko_krv", 21L, 1L, 3L, "해 아래에서 수고하는 모든 수고가 사람에게 무엇이 유익한가")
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
        // 한국어 (Korean)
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
            body = "인도자: 여호와는 나의 목자시니 내게 부족함이 없으리로다\n회중: 그가 나를 푸른 풀밭에 누이시며 쉴 만한 물 가로 인도하시는도다\n인도자: 내 영혼을 소생시키시고 자기 이름을 위하여 의의 길로 인도하시는도다\n회중: 내가 사망의 음침한 골짜기로 다닐지라도 해를 두려워하지 않을 것은 주께서 나와 함께 하심이라\n인도자: 내 평생에 선하심과 인자하심이 반드시 나를 따르리니\n회중: 내가 여호와의 집에 영원히 살리로다 아멘",
            sort_order = 4L,
        )

        // 몽골어 (Mongolian)
        q.upsertAppendixEntry(
            slug = "apostles_creed",
            language_code = "mn",
            category = "CREED",
            title = "Элч нарын итгэлийн тунхаг",
            body = "Би тэнгэр ба газрыг бүтээгч Төгс хүчит Эцэг Бурханд итгэнэ. Мөн Түүний цорын ганц Хүү, бидний Эзэн Есүс Христэд итгэнэ. Тэрбээр Ариун Сүнсээр олдсоноор онгон Мариагаас төрж, Понти Пилатын үед зовж, загалмайд цовдлогдон нас барж, оршуулагдсан. Гурав дахь өдөртөө үхэгсдээс дахин амилж, тэнгэрт өргөгдөн Төгс хүчит Эцэг Бурханы баруун гарт заларсан. Тэндээс амьд болон үхэгсдийг шүүхээр эргэн ирнэ. Би Ариун Сүнс, ариун бүх нийтийн чуулган, ариун хүмүүсийн нөхөрлөл, гэм нүглийн уучлал, бие махбодын дахин амилал болон мөнх амьдралд итгэнэ. Амен.",
            sort_order = 1L,
        )
        q.upsertAppendixEntry(
            slug = "lords_prayer",
            language_code = "mn",
            category = "PRAYER",
            title = "Эзэний залбирал",
            body = "Тэнгэр дэх бидний Эцэг минь, Таны нэр ариунаар дуурсгагдаг. Таны хаанчлал ирэх болтугай. Хүсэл тань тэнгэрт шигээ газарт биелэгдэх болтугай. Өдөр тутмын минь талхыг өнөөдөр бидэнд өгөөч. Бидэнд гэм хийгчдийг бид уучилсан шиг бидний гэмийг уучлаач. Биднийг сорилтод бүү оруулаач, харин муугаас гэтэлгээч. Учир нь хаанчлал, хүч чадал, алдар нь үүрд Таных болой. Амен.",
            sort_order = 2L,
        )
        q.upsertAppendixEntry(
            slug = "ten_commandments",
            language_code = "mn",
            category = "LAW",
            title = "Арван хууль",
            body = "1. Надаас өөр бурхадтай байх ёсгүй.\n2. Өөртөө сийлмэл шүтээн бүү хий.\n3. ЭЗЭН Бурханыхаа нэрийг хий дэмий бүү дууд.\n4. Амралтын өдрийг санаж, ариунаар сахь.\n5. Эцэг эхээ хүндэл.\n6. Хүн бүү ал.\n7. Завхайрал бүү үйлд.\n8. Бүү хулгайл.\n9. Хөршийнхөө эсрэг худал гэрчлэл бүү хий.\n10. Хөршийнхөө зүйлд бүү шуна.",
            sort_order = 3L,
        )
        q.upsertAppendixEntry(
            slug = "responsive_reading",
            language_code = "mn",
            category = "RESPONSIVE",
            title = "Хариулан унших үг",
            body = "Удирдагч: ЭЗЭН бол миний хоньчин. Надад дутагдах зүйл үгүй.\nЧуулган: Тэр намайг ногоон бэлчээрт хэвтүүлж, нам гүм усны дэргэд хөтөлдөг.\nУдирдагч: Тэр миний сэтгэлийг сэргээж, Өөрийн нэрийн төлөө зөвт байдлын замаар намайг дагуулдаг.\nЧуулган: Би үхлийн сүүдэртэй хөндийгөөр алхавч, муугаас айхгүй. Учир нь Та надтай хамт байна.\nУдирдагч: Миний амьдралын бүхий л өдөрт сайн сайхан хийгээд энэрэл намайг дагана.\nЧуулган: Би ЭЗЭНий өргөөнд үүрд орших болно. Амен.",
            sort_order = 4L,
        )

        // 영어 (English)
        q.upsertAppendixEntry(
            slug = "apostles_creed",
            language_code = "en",
            category = "CREED",
            title = "Apostles' Creed",
            body = "I believe in God, the Father Almighty, Creator of heaven and earth, and in Jesus Christ, His only Son, our Lord, who was conceived by the Holy Spirit, born of the Virgin Mary, suffered under Pontius Pilate, was crucified, died, and was buried. On the third day He rose again from the dead. He ascended into heaven and is seated at the right hand of God the Father Almighty. From there He will come to judge the living and the dead. I believe in the Holy Spirit, the holy catholic church, the communion of saints, the forgiveness of sins, the resurrection of the body, and the life everlasting. Amen.",
            sort_order = 1L,
        )
        q.upsertAppendixEntry(
            slug = "lords_prayer",
            language_code = "en",
            category = "PRAYER",
            title = "The Lord's Prayer",
            body = "Our Father in heaven, hallowed be Your name. Your kingdom come, Your will be done, on earth as it is in heaven. Give us this day our daily bread, and forgive us our debts, as we also have forgiven our debtors. And lead us not into temptation, but deliver us from evil. For Yours is the kingdom and the power and the glory, forever. Amen.",
            sort_order = 2L,
        )
        q.upsertAppendixEntry(
            slug = "ten_commandments",
            language_code = "en",
            category = "LAW",
            title = "Ten Commandments",
            body = "1. You shall have no other gods before Me.\n2. You shall not make for yourself an idol.\n3. You shall not misuse the name of the LORD your God.\n4. Remember the Sabbath day by keeping it holy.\n5. Honor your father and your mother.\n6. You shall not murder.\n7. You shall not commit adultery.\n8. You shall not steal.\n9. You shall not give false testimony against your neighbor.\n10. You shall not covet anything that belongs to your neighbor.",
            sort_order = 3L,
        )
        q.upsertAppendixEntry(
            slug = "responsive_reading",
            language_code = "en",
            category = "RESPONSIVE",
            title = "Responsive Reading",
            body = "Leader: The LORD is my shepherd; I shall not want.\nCongregation: He makes me lie down in green pastures; He leads me beside still waters.\nLeader: He restores my soul; He leads me in paths of righteousness for His name's sake.\nCongregation: Even though I walk through the valley of the shadow of death, I will fear no evil, for You are with me.\nLeader: Surely goodness and mercy shall follow me all the days of my life.\nCongregation: And I shall dwell in the house of the LORD forever. Amen.",
            sort_order = 4L,
        )

        // 중국어 간체 (Chinese Simplified)
        q.upsertAppendixEntry(
            slug = "apostles_creed",
            language_code = "zh-Hans",
            category = "CREED",
            title = "使徒信经",
            body = "我信上帝，全能的父，创造天地的主。我信我主耶稣基督，上帝独生的子；因圣灵感孕，由童贞女马利亚所生；在本丢彼拉多手下受难，被钉于十字架，受死，埋葬；第三天从死里复活；升天，坐在全能父上帝的右边；将来必从那里降临，审判活人死人。我信圣灵；我信圣而公之教会；我信圣徒相通；我信罪得赦免；我信身体复活；我信永生。阿们。",
            sort_order = 1L,
        )
        q.upsertAppendixEntry(
            slug = "lords_prayer",
            language_code = "zh-Hans",
            category = "PRAYER",
            title = "主祷文",
            body = "我们在天上的父，愿人都尊你的名为圣。愿你的国降临。愿你的旨意行在地上，如同行在天上。我们日用的饮食，今日赐给我们。免我们的债，如同我们免了人的债。不叫我们遇见试探，救我们脱离凶恶。因为国度、权柄、荣耀，全是你的，直到永远。阿们。",
            sort_order = 2L,
        )
        q.upsertAppendixEntry(
            slug = "ten_commandments",
            language_code = "zh-Hans",
            category = "LAW",
            title = "十诫",
            body = "一、除了我以外，你不可有别的神。\n二、不可为自己雕刻偶像。\n三、不可妄称耶和华你神的名。\n四、当记念安息日，守为圣日。\n五、当孝敬父母。\n六、不可杀人。\n七、不可奸淫。\n八、不可偷盗。\n九、不可作假见证陷害人。\n十、不可贪恋人的房屋与一切所有的。",
            sort_order = 3L,
        )
        q.upsertAppendixEntry(
            slug = "responsive_reading",
            language_code = "zh-Hans",
            category = "RESPONSIVE",
            title = "启应经文",
            body = "启：耶和华是我的牧者，我必不至缺乏。\n应：他使我躺卧在青草地上，领我在可安歇的水边。\n启：他使我的灵魂苏醒，为自己的名引导我走义路。\n应：我虽然行过死荫的幽谷，也不怕遭害，因为你与我同在。\n启：我一生一世必有恩惠慈爱随着我。\n应：我且要住在耶和华的殿中，直到永远。阿们。",
            sort_order = 4L,
        )

        // 일본어 (Japanese)
        q.upsertAppendixEntry(
            slug = "apostles_creed",
            language_code = "ja",
            category = "CREED",
            title = "使徒信条",
            body = "われは天地の造り主、全能の父なる神を信ず。われはその独り子、われらの主イエス・キリストを信ず。主は聖霊によりてやどり、おとめマリヤより生まれ、ポンテオ・ピラトのもとに苦しみを受け、十字架につけられ、死にて葬られ、三日目に死人のうちよりよみがえり、天に昇り、全能の父なる神の右に座したまえり。かしこより来たりて、生ける者と死ねる者とを審きたまわん。われは聖霊を信ず。聖なる公同の教会、聖徒の交わり、罪の赦し、からだのよみがえり、とこしえの命を信ず。アーメン。",
            sort_order = 1L,
        )
        q.upsertAppendixEntry(
            slug = "lords_prayer",
            language_code = "ja",
            category = "PRAYER",
            title = "主の祈り",
            body = "天にまします我らの父よ、願わくは御名をあがめさせたまえ。御国を来たらせたまえ。御心の天になるごとく、地にもなさせたまえ。我らの日用の糧を、今日も与えたまえ。我らに罪を犯す者を我らが赦すごとく、我らの罪をも赦したまえ。我らを試みに遭わせず、悪より救い出したまえ。国と力と栄えとは、限りなく汝のものなればなり。アーメン。",
            sort_order = 2L,
        )
        q.upsertAppendixEntry(
            slug = "ten_commandments",
            language_code = "ja",
            category = "LAW",
            title = "十戒",
            body = "一、あなたはわたしのほかに、なにものをも神としてはならない。\n二、自分のために刻んだ像を造ってはならない。\n三、あなたの神、主の名をみだりに唱えてはならない。\n四、安息日を覚えて、これを聖とせよ。\n五、あなたの父と母を敬え。\n六、あなたは殺してはならない。\n七、あなたは姦淫してはならない。\n八、あなたは盗んではならない。\n九、あなたの隣人について偽証してはならない。\n十、あなたの隣人の家をむさぼってはならない。",
            sort_order = 3L,
        )
        q.upsertAppendixEntry(
            slug = "responsive_reading",
            language_code = "ja",
            category = "RESPONSIVE",
            title = "交読文",
            body = "司会: 主はわたしの牧者であって、わたしには乏しいことがない。\n会衆: 主はわたしを緑の牧場に伏させ、いこいの汀に伴われる。\n司会: 主はわたしのたましいを生きかえらせ、御名のためにわたしを正しい道に導かれる。\n会衆: たといわたしは死の陰の谷を歩むとも、災を恐れない。あなたがわたしと共におられるからである。\n司会: わたしの生きているかぎり、必ず恵みといつくしみとがわたしに伴うであろう。\n会衆: わたしはとこしえに主の家に住むであろう。アーメン。",
            sort_order = 4L,
        )

        // 중국어 번체 (Chinese Traditional)
        q.upsertAppendixEntry(
            slug = "apostles_creed",
            language_code = "zh-Hant",
            category = "CREED",
            title = "使徒信經",
            body = "我信上帝，全能的父，創造天地的主。我信我主耶穌基督，上帝獨生的子；因聖靈感孕，由童貞女馬利亞所生；在本丟彼拉多手下受難，被釘於十字架，受死，埋葬；第三天從死裡復活；升天，坐在全能父上帝的右邊；將來必從那裡降臨，審判活人死人。我信聖靈；我信聖而公之教會；我信聖徒相通；我信罪得赦免；我信身體復活；我信永生。阿們。",
            sort_order = 1L,
        )
        q.upsertAppendixEntry(
            slug = "lords_prayer",
            language_code = "zh-Hant",
            category = "PRAYER",
            title = "主禱文",
            body = "我們在天上的父，願人都尊你的名為聖。願你的國降臨。願你的旨意行在地上，如同行在天上。我們日用的飲食，今日賜給我們。免我們的債，如同我們免了人的債。不叫我們遇見試探，救我們脫離兇惡。因為國度、權柄、榮耀，全是你的，直到永遠。阿們。",
            sort_order = 2L,
        )
        q.upsertAppendixEntry(
            slug = "ten_commandments",
            language_code = "zh-Hant",
            category = "LAW",
            title = "十誡",
            body = "一、除了我以外，你不可有別的神。\n二、不可為自己雕刻偶像。\n三、不可妄稱耶和華你神的名。\n四、當記念安息日，守為聖日。\n五、當孝敬父母。\n六、不可殺人。\n七、不可姦淫。\n八、不可偷盜。\n九、不可作假見證陷害人。\n十、不可貪戀人的房屋與一切所有的。",
            sort_order = 3L,
        )
        q.upsertAppendixEntry(
            slug = "responsive_reading",
            language_code = "zh-Hant",
            category = "RESPONSIVE",
            title = "啟應經文",
            body = "啟：耶和華是我的牧者，我必不至缺乏。\n應：他使我躺臥在青草地上，領我在可安歇的水邊。\n啟：他使我的靈魂甦醒，為自己的名引導我走義路。\n應：我雖然行過死蔭的幽谷，也不怕遭害，因為你與我同在。\n啟：我一生一世必有恩惠慈愛隨著我。\n應：我且要住在耶和華的殿中，直到永遠。阿們。",
            sort_order = 4L,
        )
    }

    private fun seedHymns(database: ContentDatabase) {
        val q = database.contentSchemaQueries
        val publicDomainHymns = listOf(
            Triple(1, "만복의 근원 하나님", "시 100:1-2") to
                "1. 만복의 근원 하나님 온 백성 찬송드리고\n저 천사여 찬송하세 찬송 성부 성자 성령 아멘",
            Triple(28, "복의 근원 강림하사", "삼상 7:12") to
                "1. 복의 근원 강림하사 찬송하게 하소서\n한량없이 자비하심 측량할 길 없도다\n\n2. 주의 크신 도움 받아 이때까지 왔으니\n이와 같이 천국에도 이르기를 바라네",
            Triple(79, "주 하나님 지으신 모든 세계", "시 8:3-4") to
                "1. 주 하나님 지으신 모든 세계 내 마음 속에 그리어 볼 때\n하늘의 별 울려 퍼지는 뇌성 주님의 권능 우주에 찼네\n\n후렴. 주님의 높고 위대하심을 내 영혼이 찬양하네",
            Triple(115, "기쁘다 구주 오셨네", "눅 2:10") to
                "1. 기쁘다 구주 오셨네 만백성 맞으라\n온 교회여 다 일어나 다 찬양하여라\n다 찬양하여라 다 찬양 찬양하여라\n\n2. 구세주 탄생했으니 찬양하여라\n세상의 만물들아 다 화답하여라\n다 화답하여라 다 화답 화답하여라\n\n3. 은혜와 진리 되신 주 다 주관하시니\n만국 백성 구주 앞에 다 경배하여라\n\n아멘",
            Triple(122, "참 반가운 성도여", "눅 2:15") to
                "1. 참 반가운 성도여 다 이리 와서\n베들레헴 성내에 가 봅시다\n\n후렴. 왕 되신 주께 경배하세\n왕 되신 주께 경배하세\n\n2. 구유에 누이신 아기를 보고\n엎드려 절하며 찬송하세\n\n아멘",
            Triple(126, "천사 찬송하기를", "눅 2:14") to
                "1. 천사 찬송하기를 거룩하신 구주께\n영광 돌려보내세 구주 오늘 나셨네\n\n후렴. 영광을 높이 계신 주께 영광을 높이 계신 주님께",
            Triple(200, "달고 오묘한 그 말씀", "시 119:105") to
                "1. 달고 오묘한 그 말씀 생명의 말씀은\n귀한 그 말씀 진실로 생명의 말씀이\n\n후렴. 아름답고 귀한 말씀 생명샘이로다",
            Triple(305, "나 같은 죄인 살리신", "엡 2:8") to
                "1. 나 같은 죄인 살리신 주 은혜 놀라워\n잃었던 생명 찾았고 광명을 얻었네\n\n2. 큰 죄악에서 건지신 주 은혜 고마워\n나 처음 믿은 그 시간 귀하고 귀하다",
            Triple(370, "주 안에 있는 나에게", "사 43:1-2") to
                "1. 주 안에 있는 나에게 딴 근심 있으랴\n십자가 밑에 나아가 내 짐을 풀었네\n\n후렴. 주님을 찬송하면서 할렐루야 할렐루야\n내 앞길 멀고 험해도 나 주님만 따라가리",
            Triple(405, "주의 친절한 팔에 안기세", "신 33:27") to
                "1. 주의 친절한 팔에 안기세 우리 맘이 평안하리니\n항상 기쁘고 복이 되겠네 영원하신 팔에 안기세\n\n후렴. 주의 팔에 그 크신 팔에 안기세",
            Triple(435, "나의 영원하신 기업", "시 73:25") to
                "1. 나의 영원하신 기업 생명보다 귀하다\n나의 갈길 다 가도록 나와 동행하소서",
            Triple(488, "이 몸의 소망 무엔가", "히 6:19") to
                "1. 이 몸의 소망 무엔가 우리 주 예수뿐일세\n우리 주 예수밖에는 믿을 이 아주 없도다\n\n후렴. 주 나의 반석이시니 그 위에 내가 서리라",
            Triple(545, "이 눈에 아무 증거 아니 뵈어도", "히 11:1") to
                "1. 이 눈에 아무 증거 아니 뵈어도\n믿음만을 가지고서 늘 걸으며\n이 귀에 아무 소리 아니 들려도\n하나님의 약속 위에 서리라",
            Triple(620, "여기에 모인 우리", "마 18:20") to
                "1. 여기에 모인 우리 주의 은총 받은 자여라\n주께서 이 자리에 함께 계심을 아노라",
        )
        publicDomainHymns.forEach { (meta, lyrics) ->
            val (number, title, ref) = meta
            q.upsertHymn(
                id = "hymn_ko_$number",
                number = number.toLong(),
                language_code = "ko",
                title = title,
                reference_verse = ref,
                lyrics = lyrics,
                is_public_domain = 1L,
                melody_url = null,
                vocal_url = null,
            )
        }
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
            title_i18n_json = """{"ko":"언약궤 3D 구조","en":"Ark of the Covenant","ja":"契約の箱 3D構造","zh-Hans":"约柜三维结构","zh-Hant":"約櫃立體結構","mn":"Гэрээний авдар"}""",
            description_i18n_json = """{"ko":"조각목과 순금으로 만든 언약궤의 규빗 크기와 재료 설명"}""",
            asset_url = "placeholder://models/ark_of_the_covenant.glb",
            thumbnail_url = null,
            dimensions_meta_json = """{"unit":"cubit","cubitToCm":45.7,"length":2.5,"width":1.5,"height":1.5,"materials":["acacia_wood","pure_gold"]}""",
            sort_order = 0L,
        )
    }
}
