package com.example.data.local

import com.example.data.model.CardEntity
import com.example.data.model.DeckAccent
import com.example.data.model.DeckEntity

object StarterDeckSeeder {
    const val DECK_HIRAGANA = "starter-deck-hiragana"
    const val DECK_KATAKANA = "starter-deck-katakana"
    const val DECK_JLPT_N5 = "starter-deck-jlpt-n5"
    const val DECK_PHRASES = "starter-deck-phrases"

    suspend fun seedIfEmpty(dao: CardsDao) {
        if (dao.countDecks() > 0) return
        val now = System.currentTimeMillis()

        val decks = listOf(
            DeckEntity(
                id = DECK_HIRAGANA,
                name = "Хирагана",
                nameEn = "Hiragana",
                nameJa = "ひらがな",
                description = "Базовая слоговая азбука с примерами слов",
                descriptionEn = "Essential Japanese syllabary with examples",
                descriptionJa = "基本的なひらがなと単語の例",
                kanjiBadge = "あ",
                accentTag = DeckAccent.VERMILION.code,
                newCardsPerDay = 15,
                maxReviewsPerDay = 100,
                createdAt = now - 4000,
                updatedAt = now - 4000
            ),
            DeckEntity(
                id = DECK_KATAKANA,
                name = "Катакана",
                nameEn = "Katakana",
                nameJa = "カタカナ",
                description = "Азбука для заимствованных слов и имён",
                descriptionEn = "Syllabary for loanwords and names",
                descriptionJa = "外来語や名前のためのカタカナ",
                kanjiBadge = "ア",
                accentTag = DeckAccent.INDIGO.code,
                newCardsPerDay = 15,
                maxReviewsPerDay = 100,
                createdAt = now - 3000,
                updatedAt = now - 3000
            ),
            DeckEntity(
                id = DECK_JLPT_N5,
                name = "JLPT N5: Основы",
                nameEn = "JLPT N5: Essentials",
                nameJa = "JLPT N5 基本語彙",
                description = "Ключевые слова и кандзи с фуриганой",
                descriptionEn = "High-frequency vocabulary & kanji with furigana",
                descriptionJa = "よく使われる基本単語と漢字",
                kanjiBadge = "語",
                accentTag = DeckAccent.MOSS.code,
                newCardsPerDay = 20,
                maxReviewsPerDay = 200,
                createdAt = now - 2000,
                updatedAt = now - 2000
            ),
            DeckEntity(
                id = DECK_PHRASES,
                name = "Повседневные фразы",
                nameEn = "Everyday Phrases",
                nameJa = "日常表現",
                description = "Живые выражения на каждый день",
                descriptionEn = "Natural expressions for daily life",
                descriptionJa = "毎日の会話で使う自然な表現",
                kanjiBadge = "話",
                accentTag = DeckAccent.OCHRE.code,
                newCardsPerDay = 10,
                maxReviewsPerDay = 100,
                createdAt = now - 1000,
                updatedAt = now - 1000
            )
        )

        val cards = buildList {
            // Hiragana
            val hiragana = listOf(
                Triple("あ", "a", "あさ (朝) — утро"),
                Triple("い", "i", "いぬ (犬) — собака"),
                Triple("う", "u", "うみ (海) — море"),
                Triple("え", "e", "えき (駅) — станция"),
                Triple("お", "o", "おちゃ (お茶) — чай"),
                Triple("か", "ka", "かぜ (風) — ветер"),
                Triple("き", "ki", "き (木) — дерево"),
                Triple("く", "ku", "くも (雲) — облако"),
                Triple("け", "ke", "いけ (池) — пруд"),
                Triple("こ", "ko", "こころ (心) — сердце"),
                Triple("さ", "sa", "さくら (桜) — сакура"),
                Triple("し", "shi", "しろ (白) — белый"),
                Triple("す", "su", "すし — суши"),
                Triple("せ", "se", "せかい (世界) — мир"),
                Triple("そ", "so", "そら (空) — небо")
            )
            hiragana.forEachIndexed { idx, (kana, roma, note) ->
                add(
                    CardEntity(
                        id = "seed-hira-${idx + 1}",
                        deckId = DECK_HIRAGANA,
                        front = kana,
                        reading = kana,
                        romaji = roma,
                        meaningRu = "Слог «$roma»",
                        meaningEn = "Syllable \"$roma\"",
                        exampleJp = note.substringBefore(" — "),
                        exampleTranslationRu = note.substringAfter(" — ", ""),
                        exampleTranslationEn = note.substringBefore(" — "),
                        tags = "kana hiragana",
                        dueAtMillis = now - (100 - idx) * 1000L,
                        createdAt = now - (200 - idx) * 1000L,
                        updatedAt = now - (200 - idx) * 1000L
                    )
                )
            }

            // Katakana
            val katakana = listOf(
                Triple("ア", "a", "アイス — мороженое / ice cream"),
                Triple("イ", "i", "インク — чернила / ink"),
                Triple("ウ", "u", "ウール — шерсть / wool"),
                Triple("エ", "e", "エコ — эко / eco"),
                Triple("オ", "o", "オアシス — оазис / oasis"),
                Triple("カ", "ka", "カメラ — камера / camera"),
                Triple("キ", "ki", "キー — ключ / key"),
                Triple("ク", "ku", "クラス — класс / class"),
                Triple("ケ", "ke", "ケーキ — торт / cake"),
                Triple("コ", "ko", "コーヒー — кофе / coffee"),
                Triple("サ", "sa", "サイン — подпись / sign"),
                Triple("シ", "shi", "シャツ — рубашка / shirt")
            )
            katakana.forEachIndexed { idx, (kana, roma, ex) ->
                val jpWord = ex.substringBefore(" — ")
                val ruEn = ex.substringAfter(" — ")
                add(
                    CardEntity(
                        id = "seed-kata-${idx + 1}",
                        deckId = DECK_KATAKANA,
                        front = kana,
                        reading = kana,
                        romaji = roma,
                        meaningRu = "Катакана «$roma»",
                        meaningEn = "Katakana \"$roma\"",
                        exampleJp = jpWord,
                        exampleTranslationRu = ruEn.substringBefore(" / "),
                        exampleTranslationEn = ruEn.substringAfter(" / "),
                        tags = "kana katakana",
                        dueAtMillis = now - (100 - idx) * 1000L,
                        createdAt = now - (180 - idx) * 1000L,
                        updatedAt = now - (180 - idx) * 1000L
                    )
                )
            }

            // JLPT N5 Vocab
            data class Vocab(
                val front: String,
                val reading: String,
                val romaji: String,
                val ru: String,
                val en: String,
                val exJp: String,
                val exRu: String,
                val exEn: String,
                val note: String = ""
            )
            val vocab = listOf(
                Vocab("日本語[にほんご]", "にほんご", "nihongo", "японский язык", "Japanese language", "日本語を勉強しています。", "Я изучаю японский язык.", "I am studying Japanese."),
                Vocab("水[みず]", "みず", "mizu", "вода (холодная)", "water (cool)", "水をください。", "Дайте, пожалуйста, воды.", "Water, please."),
                Vocab("山[やま]", "やま", "yama", "гора", "mountain", "あの山はとても高いです。", "Та гора очень высокая.", "That mountain is very tall."),
                Vocab("川[かわ]", "かわ", "kawa", "река", "river", "静かな川が流れています。", "Течёт тихая река.", "A quiet river flows."),
                Vocab("空[そら]", "そら", "sora", "небо", "sky", "今日の空は青いです。", "Сегодня небо голубое.", "The sky is blue today."),
                Vocab("花[はな]", "はな", "hana", "цветок", "flower", "庭にきれいな花があります。", "В саду есть красивый цветок.", "There is a pretty flower in the garden."),
                Vocab("雨[あめ]", "あめ", "ame", "дождь", "rain", "雨が降っています。", "Идёт дождь.", "It is raining."),
                Vocab("風[かぜ]", "かぜ", "kaze", "ветер", "wind", "涼しい風が吹いています。", "Дует прохладный ветер.", "A cool breeze is blowing."),
                Vocab("心[こころ]", "こころ", "kokoro", "сердце, душа", "heart, mind", "心が落ち着きます。", "На душе становится спокойно.", "My mind feels calm."),
                Vocab("時間[じかん]", "じかん", "jikan", "время", "time", "時間がありません。", "У меня нет времени.", "I have no time."),
                Vocab("食[た]べます", "たべます", "tabemasu", "есть, кушать", "to eat", "朝ごはんを食べます。", "Я завтракаю.", "I eat breakfast.", "Глагол II группы (ru-verb)"),
                Vocab("飲[の]みます", "のみます", "nomimasu", "пить", "to drink", "緑茶を飲みます。", "Я пью зелёный чай.", "I drink green tea.", "Глагол I группы (u-verb)"),
                Vocab("読[よ]みます", "よみます", "yomimasu", "читать", "to read", "毎日、本を読みます。", "Каждый день читаю книги.", "I read a book every day."),
                Vocab("書[か]きます", "かきます", "kakimasu", "писать", "to write", "漢字を書きます。", "Я пишу кандзи.", "I write kanji."),
                Vocab("聞[き]きます", "ききます", "kikimasu", "слушать, спрашивать", "to listen / ask", "音楽を聞きます。", "Я слушаю музыку.", "I listen to music."),
                Vocab("見[み]ます", "みます", "mimasu", "смотреть, видеть", "to see / watch", "映画を見ました。", "Я посмотрел фильм.", "I watched a movie."),
                Vocab("静[しず]か", "しずか", "shizuka", "тихий, спокойный", "quiet, peaceful", "ここはとても静かです。", "Здесь очень тихо.", "It is very quiet here.", "na-прилагательное"),
                Vocab("美[うつく]しい", "うつくしい", "utsukushii", "красивый, прекрасный", "beautiful", "美しい景色ですね。", "Какой прекрасный пейзаж!", "What a beautiful view!", "i-прилагательное"),
                Vocab("友達[ともだち]", "ともだち", "tomodachi", "друг", "friend", "友達と京都へ行きました。", "Я ездил в Киото с другом.", "I went to Kyoto with a friend."),
                Vocab("明日[あした]", "あした", "ashita", "завтра", "tomorrow", "また明日会いましょう。", "Увидимся завтра.", "See you tomorrow.")
            )
            vocab.forEachIndexed { idx, v ->
                add(
                    CardEntity(
                        id = "seed-n5-${idx + 1}",
                        deckId = DECK_JLPT_N5,
                        front = v.front,
                        reading = v.reading,
                        romaji = v.romaji,
                        meaningRu = v.ru,
                        meaningEn = v.en,
                        exampleJp = v.exJp,
                        exampleTranslationRu = v.exRu,
                        exampleTranslationEn = v.exEn,
                        notes = v.note,
                        tags = "jlpt-n5 vocab",
                        dueAtMillis = now - (100 - idx) * 1000L,
                        createdAt = now - (160 - idx) * 1000L,
                        updatedAt = now - (160 - idx) * 1000L
                    )
                )
            }

            // Everyday Phrases
            val phrases = listOf(
                Vocab("おはようございます", "おはようございます", "ohayou gozaimasu", "доброе утро (вежл.)", "good morning (polite)", "おはようございます！今日もいい天気ですね。", "Доброе утро! Сегодня хорошая погода.", "Good morning! Nice weather today."),
                Vocab("こんにちは", "こんにちは", "konnichiwa", "добрый день", "hello / good afternoon", "こんにちは、お元気ですか。", "Добрый день, как ваши дела?", "Hello, how are you?"),
                Vocab("こんばんは", "こんばんは", "konbanwa", "добрый вечер", "good evening", "こんばんは、遅くなってすみません。", "Добрый вечер, простите за опоздание.", "Good evening, sorry I'm late."),
                Vocab("ありがとうございます", "ありがとうございます", "arigatou gozaimasu", "большое спасибо", "thank you very much", "手伝ってくれてありがとうございます。", "Большое спасибо за помощь.", "Thank you for helping me."),
                Vocab("すみません", "すみません", "sumimasen", "извините / простите", "excuse me / sorry", "すみません、駅はどこですか。", "Извините, где находится станция?", "Excuse me, where is the station?"),
                Vocab("お願[ねが]いします", "おねがいします", "onegaishimasu", "пожалуйста (просьба)", "please (request)", "もう一度お願いします。", "Ещё раз, пожалуйста.", "One more time, please."),
                Vocab("いただきます", "いただきます", "itadakimasu", "приятного аппетита (перед едой)", "thank you for the meal", "温かいスープ、いただきます。", "Тёплый суп, приятного аппетита!", "Warm soup—thanks for the meal."),
                Vocab("ごちそうさまでした", "ごちそうさまでした", "gochisousama deshita", "спасибо за еду", "thank you for the meal (after)", "とても美味しかったです。ごちそうさまでした。", "Было очень вкусно. Спасибо за еду!", "It was delicious. Thanks for the meal."),
                Vocab("大丈夫[だいじょうぶ]です", "だいじょうぶです", "daijoubu desu", "всё в порядке", "it's okay / I'm fine", "心配しないで、大丈夫です。", "Не переживай, всё в порядке.", "Don't worry, it's all right."),
                Vocab("わかりました", "わかりました", "wakarimashita", "понял(а)", "understood / got it", "はい、よくわかりました。", "Да, всё хорошо понял.", "Yes, I understand clearly."),
                Vocab("気[き]をつけて", "きをつけて", "ki o tsukete", "береги себя / осторожно", "take care / be careful", "夜道なので気をつけてくださいね。", "Вечером темно, будь осторожен.", "It's dark out, so take care."),
                Vocab("お疲[つか]れ様[さま]です", "おつかれさまです", "otsukaresama desu", "хорошо потрудились", "good work / thanks for your effort", "今日も一日お疲れ様です。", "Спасибо за сегодняшний труд.", "Thanks for all your hard work today.")
            )
            phrases.forEachIndexed { idx, v ->
                add(
                    CardEntity(
                        id = "seed-phr-${idx + 1}",
                        deckId = DECK_PHRASES,
                        front = v.front,
                        reading = v.reading,
                        romaji = v.romaji,
                        meaningRu = v.ru,
                        meaningEn = v.en,
                        exampleJp = v.exJp,
                        exampleTranslationRu = v.exRu,
                        exampleTranslationEn = v.exEn,
                        tags = "phrases speaking",
                        dueAtMillis = now - (100 - idx) * 1000L,
                        createdAt = now - (140 - idx) * 1000L,
                        updatedAt = now - (140 - idx) * 1000L
                    )
                )
            }
        }

        dao.upsertDecks(decks)
        dao.upsertCards(cards)
        seedMissingUiDecks(dao)
    }

    /**
     * Adds the Smartphone UI and OS UI decks for existing users too.
     * Uses getDeckById (includes soft-deleted rows) so deliberately deleted decks stay deleted.
     */
    suspend fun seedMissingUiDecks(dao: CardsDao) {
        val now = System.currentTimeMillis()
        if (dao.getDeckById(UiDecksData.DECK_SMARTPHONE_UI) == null) {
            dao.upsertDeck(UiDecksData.smartphoneDeck(now))
            dao.upsertCards(UiDecksData.buildSmartphoneCards(now))
        }
        if (dao.getDeckById(UiDecksData.DECK_OS_UI) == null) {
            dao.upsertDeck(UiDecksData.osDeck(now))
            dao.upsertCards(UiDecksData.buildOsCards(now))
        }
    }
}
