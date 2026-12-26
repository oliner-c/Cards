package com.example.data.local

import com.example.data.model.CardEntity
import com.example.data.model.DeckAccent
import com.example.data.model.DeckEntity

internal data class UiCardSeed(
    val front: String,
    val reading: String,
    val romaji: String,
    val ru: String,
    val en: String,
    val exJp: String,
    val exRu: String,
    val exEn: String,
    val categoryTag: String,
    val note: String = ""
)

internal object UiDecksData {
    const val DECK_SMARTPHONE_UI = "starter-deck-smartphone-ui"
    const val DECK_OS_UI = "starter-deck-os-ui"

    fun smartphoneDeck(now: Long): DeckEntity = DeckEntity(
        id = DECK_SMARTPHONE_UI,
        name = "Smartphone UI",
        nameEn = "Smartphone UI",
        nameJa = "スマホUI",
        description = "Системные слова смартфона (Android / iOS) для перехода на японский",
        descriptionEn = "Essential Android & iOS system terms for switching to Japanese",
        descriptionJa = "スマホ（Android / iOS）を日本語で使うための基本用語",
        kanjiBadge = "携",
        accentTag = DeckAccent.INDIGO.code,
        newCardsPerDay = 20,
        maxReviewsPerDay = 200,
        createdAt = now - 500,
        updatedAt = now - 500
    )

    fun osDeck(now: Long): DeckEntity = DeckEntity(
        id = DECK_OS_UI,
        name = "OS UI",
        nameEn = "OS UI",
        nameJa = "OS UI",
        description = "Системные термины Windows, macOS и Linux для жизни на японском",
        descriptionEn = "Essential Windows, macOS & Linux interface terms in Japanese",
        descriptionJa = "PC・OS（Windows / macOS / Linux）の日本語インターフェース用語",
        kanjiBadge = "機",
        accentTag = DeckAccent.OCHRE.code,
        newCardsPerDay = 20,
        maxReviewsPerDay = 200,
        createdAt = now - 400,
        updatedAt = now - 400
    )

    fun buildSmartphoneCards(now: Long): List<CardEntity> = smartphoneSeeds.mapIndexed { idx, s ->
        CardEntity(
            id = "seed-smui-${idx + 1}",
            deckId = DECK_SMARTPHONE_UI,
            front = s.front,
            reading = s.reading,
            romaji = s.romaji,
            meaningRu = s.ru,
            meaningEn = s.en,
            exampleJp = s.exJp,
            exampleTranslationRu = s.exRu,
            exampleTranslationEn = s.exEn,
            notes = s.note,
            tags = "smartphone-ui ${s.categoryTag}",
            dueAtMillis = now - (200 - idx) * 1000L,
            createdAt = now - (200 - idx) * 1000L,
            updatedAt = now - (200 - idx) * 1000L
        )
    }

    fun buildOsCards(now: Long): List<CardEntity> = osSeeds.mapIndexed { idx, s ->
        CardEntity(
            id = "seed-osui-${idx + 1}",
            deckId = DECK_OS_UI,
            front = s.front,
            reading = s.reading,
            romaji = s.romaji,
            meaningRu = s.ru,
            meaningEn = s.en,
            exampleJp = s.exJp,
            exampleTranslationRu = s.exRu,
            exampleTranslationEn = s.exEn,
            notes = s.note,
            tags = "os-ui ${s.categoryTag}",
            dueAtMillis = now - (200 - idx) * 1000L,
            createdAt = now - (200 - idx) * 1000L,
            updatedAt = now - (200 - idx) * 1000L
        )
    }

    private val smartphoneSeeds = listOf(
        // Navigation, Settings & Common Actions
        UiCardSeed("設定[せってい]", "せってい", "settei", "Настройки", "Settings", "設定を開いて言語を変更します。", "Откройте настройки и измените язык.", "Open Settings to change the language.", "settings"),
        UiCardSeed("ホーム画面[がめん]", "ほーむがめん", "hoomu gamen", "Главный экран", "Home screen", "ホーム画面にウィジェットを追加する。", "Добавить виджет на главный экран.", "Add a widget to the home screen.", "settings"),
        UiCardSeed("ロック画面[がめん]", "ろっくがめん", "rokku gamen", "Экран блокировки", "Lock screen", "ロック画面に通知を表示しない。", "Не показывать уведомления на экране блокировки.", "Hide notifications on the lock screen.", "settings"),
        UiCardSeed("通知[つうち]", "つうち", "tsuuchi", "Уведомление", "Notification", "新しい通知が3件あります。", "Есть 3 новых уведомления.", "You have 3 new notifications.", "settings"),
        UiCardSeed("クイック設定[せってい]", "くいっくせってい", "kuikku settei", "Быстрые настройки (шторка)", "Quick Settings / Control Center", "画面の上からスワイプしてクイック設定を開く。", "Свайпните сверху, чтобы открыть быстрые настройки.", "Swipe down to open Quick Settings.", "settings", "На iOS: コントロールセンター"),
        UiCardSeed("検索[けんさく]", "けんさく", "kensaku", "Поиск", "Search", "アプリを検索してください。", "Найдите нужное приложение.", "Search for an app.", "settings"),
        UiCardSeed("戻[もど]る", "もどる", "modoru", "Назад", "Back", "前の画面に戻る。", "Вернуться на предыдущий экран.", "Go back to the previous screen.", "actions"),
        UiCardSeed("次[つぎ]へ", "つぎへ", "tsugi e", "Далее", "Next", "入力が終わったら「次へ」をタップ。", "Когда закончите ввод, нажмите «Далее».", "Tap Next when finished entering.", "actions"),
        UiCardSeed("完了[かんりょう]", "かんりょう", "kanryou", "Готово", "Done", "設定が完了しました。", "Настройка завершена.", "Setup is complete.", "actions"),
        UiCardSeed("キャンセル", "きゃんせる", "kyanseru", "Отмена", "Cancel", "変更をキャンセルしますか？", "Отменить изменения?", "Cancel changes?", "actions"),
        UiCardSeed("保存[ほぞん]", "ほぞん", "hozon", "Сохранить", "Save", "写真を端末に保存しました。", "Фото сохранено на устройство.", "Photo saved to device.", "actions"),
        UiCardSeed("削除[さくじょ]", "さくじょ", "sakujo", "Удалить", "Delete", "このアイテムを削除しますか？", "Удалить этот элемент?", "Delete this item?", "actions"),
        UiCardSeed("編集[へんしゅう]", "へんしゅう", "henshuu", "Редактировать", "Edit", "連絡先を編集する。", "Редактировать контакт.", "Edit contact.", "actions"),
        UiCardSeed("共有[きょうゆう]", "きょうゆう", "kyouyuu", "Поделиться", "Share", "リンクを友達と共有する。", "Поделиться ссылкой с другом.", "Share the link with a friend.", "actions"),
        UiCardSeed("閉[と]じる", "とじる", "tojiru", "Закрыть", "Close", "すべてのタブを閉じる。", "Закрыть все вкладки.", "Close all tabs.", "actions"),
        UiCardSeed("選択[せんたく]", "せんたく", "sentaku", "Выбрать", "Select", "削除する写真を選択してください。", "Выберите фото для удаления.", "Select photos to delete.", "actions"),
        UiCardSeed("すべて選択[せんたく]", "すべてせんたく", "subete sentaku", "Выбрать всё", "Select all", "テキストをすべて選択してコピー。", "Выбрать весь текст и скопировать.", "Select all text and copy.", "actions"),
        UiCardSeed("コピー", "こぴー", "kopii", "Копировать", "Copy", "テキストをコピーしました。", "Текст скопирован.", "Text copied.", "actions"),
        UiCardSeed("貼[は]り付[つ]け", "はりつけ", "haritsuke", "Вставить", "Paste", "ここに貼り付け。", "Вставить сюда.", "Paste here.", "actions", "Также встречается: ペースト"),
        UiCardSeed("切[き]り取[と]り", "きりとり", "kiritori", "Вырезать", "Cut", "選択した文字を切り取る。", "Вырезать выделенный текст.", "Cut selected text.", "actions"),
        UiCardSeed("元[もと]に戻[もど]す", "もとにもどす", "moto ni modosu", "Отменить действие", "Undo", "直前の操作を元に戻す。", "Отменить последнее действие.", "Undo the last action.", "actions"),
        UiCardSeed("許可[きょか]", "きょか", "kyoka", "Разрешить", "Allow", "カメラへのアクセスを許可しますか？", "Разрешить доступ к камере?", "Allow access to the camera?", "actions"),
        UiCardSeed("許可[きょか]しない", "きょかしない", "kyoka shinai", "Не разрешать / Запретить", "Don't allow / Deny", "位置情報の利用を許可しない。", "Запретить доступ к геолокации.", "Don't allow location access.", "actions"),
        UiCardSeed("同意[どうい]する", "どういする", "doui suru", "Согласиться", "Agree", "利用規約に同意する。", "Принять условия использования.", "Agree to the terms of service.", "actions"),
        UiCardSeed("スキップ", "すきっぷ", "sukippu", "Пропустить", "Skip", "この手順をスキップする。", "Пропустить этот шаг.", "Skip this step.", "actions"),
        UiCardSeed("続[つづ]ける", "つづける", "tsuzukeru", "Продолжить", "Continue", "アカウントで続ける。", "Продолжить с аккаунтом.", "Continue with account.", "actions"),
        UiCardSeed("詳細[しょうさい]", "しょうさい", "shousai", "Подробнее / Детали", "Details / More info", "詳細を確認してください。", "Проверьте подробности.", "Check the details.", "actions"),
        UiCardSeed("その他[た]", "そのた", "sonota", "Ещё / Прочее", "More / Other", "その他のオプションを表示。", "Показать другие параметры.", "Show more options.", "actions"),
        UiCardSeed("確認[かくにん]", "かくにん", "kakunin", "Подтвердить / Проверить", "Confirm", "内容を確認して送信。", "Проверьте данные и отправьте.", "Confirm details and send.", "actions"),
        UiCardSeed("オン / オフ", "おん / おふ", "on / ofu", "Вкл. / Выкл.", "On / Off", "自動更新をオンにする。", "Включить автообновление.", "Turn on auto-update.", "actions"),

        // Connectivity & Network
        UiCardSeed("機内[きない]モード", "きないもーど", "kinai moodo", "Режим полёта", "Airplane mode", "飛行機では機内モードをオンにします。", "В самолёте включите режим полёта.", "Turn on Airplane mode on a flight.", "network"),
        UiCardSeed("モバイルデータ通信[つうしん]", "もばいるでーたつうしん", "mobairu deeta tsuushin", "Мобильные данные", "Mobile data", "モバイルデータ通信がオフです。", "Мобильные данные выключены.", "Mobile data is turned off.", "network"),
        UiCardSeed("ローミング", "ろーみんぐ", "roomingu", "Роуминг данных", "Data roaming", "海外でデータローミングをオフにする。", "Выключить роуминг данных за границей.", "Turn off data roaming abroad.", "network"),
        UiCardSeed("テザリング", "てざりんぐ", "tezaringu", "Точка доступа / Режим модема", "Hotspot / Tethering", "テザリングでPCに接続する。", "Подключить ПК через точку доступа.", "Connect a PC via hotspot.", "network", "На iOS: インターネット共有"),
        UiCardSeed("接続済[せつぞくず]み", "せつぞくずみ", "setsuzokuzumi", "Подключено", "Connected", "Wi-Fiに接続済みです。", "Подключено к Wi-Fi.", "Connected to Wi-Fi.", "network"),
        UiCardSeed("未接続[みせつぞく]", "みせつぞく", "misetsuzoku", "Не подключено", "Not connected", "イヤホンは未接続です。", "Наушники не подключены.", "Earbuds are not connected.", "network"),
        UiCardSeed("圏外[けんがい]", "けんがい", "kengai", "Нет сети / Вне зоны действия", "No service", "地下なので圏外になりました。", "В метро пропала сеть.", "Lost signal underground.", "network"),
        UiCardSeed("ペアリング", "ぺありんぐ", "pearingu", "Сопряжение (Bluetooth)", "Pairing", "新しいデバイスをペアリングする。", "Сопрячь новое устройство.", "Pair a new device.", "network"),
        UiCardSeed("近[ちか]くのデバイス", "ちかくのでばいす", "chikaku no debaisu", "Устройства рядом", "Nearby devices", "近くのデバイスを検索中…", "Поиск устройств поблизости…", "Scanning for nearby devices…", "network"),
        UiCardSeed("電波[でんぱ]", "でんぱ", "denpa", "Сигнал сети", "Signal", "電波が弱いです。", "Сигнал слабый.", "The signal is weak.", "network"),

        // Display, Sound & Battery
        UiCardSeed("画面[がめん]の明[あか]るさ", "がめんのあかるさ", "gamen no akarusa", "Яркость экрана", "Screen brightness", "画面の明るさを少し下げる。", "Немного уменьшить яркость экрана.", "Lower screen brightness slightly.", "device"),
        UiCardSeed("自動調整[じどうちょうせい]", "じどうちょうせい", "jidou chousei", "Автонастройка (автояркость)", "Auto-adjust / Auto-brightness", "明るさの自動調整をオンにする。", "Включить автояркость.", "Enable auto-brightness.", "device"),
        UiCardSeed("ダークモード", "だーくもーど", "daaku moodo", "Тёмная тема", "Dark mode", "夜はダークモードが見やすいです。", "Ночью удобнее тёмная тема.", "Dark mode is easier on the eyes at night.", "device"),
        UiCardSeed("自動[じどう]ロック", "じどうろっく", "jidou rokku", "Автоблокировка экрана", "Auto-lock / Screen timeout", "自動ロックを5分に設定。", "Установить автоблокировку на 5 минут.", "Set Auto-lock to 5 minutes.", "device", "На Android: 画面消灯"),
        UiCardSeed("壁紙[かべがみ]", "かべがみ", "kabegami", "Обои", "Wallpaper", "新しい壁紙を選びました。", "Выбрал новые обои.", "Picked a new wallpaper.", "device"),
        UiCardSeed("画面[がめん]の回転[かいてん]", "がめんのかいてん", "gamen no kaiten", "Автоповорот экрана", "Auto-rotate", "画面の回転をロックする。", "Заблокировать поворот экрана.", "Lock screen rotation.", "device"),
        UiCardSeed("文字[もじ]サイズ", "もじさいず", "moji saizu", "Размер шрифта", "Font size", "文字サイズを大きくする。", "Увеличить размер шрифта.", "Increase the font size.", "device"),
        UiCardSeed("マナーモード", "まなーもーど", "manaa moodo", "Беззвучный режим", "Silent / Manner mode", "電車内ではマナーモードにしましょう。", "В поезде включите беззвучный режим.", "Switch to silent mode on the train.", "device"),
        UiCardSeed("消音[しょうおん]", "しょうおん", "shouon", "Выключить звук / Мьют", "Mute", "マイクを消音にする。", "Выключить микрофон.", "Mute the microphone.", "device", "Также: ミュート"),
        UiCardSeed("おやすみモード", "おやすみもーど", "oyasumi moodo", "Не беспокоить", "Do Not Disturb", "寝る前におやすみモードを設定。", "Перед сном включить «Не беспокоить».", "Turn on Do Not Disturb before sleep.", "device", "Также: 集中モード / サイレント"),
        UiCardSeed("着信音[ちゃくしんおん]", "ちゃくしんおん", "chakushin'on", "Рингтон / Мелодия звонка", "Ringtone", "着信音を変更する。", "Изменить мелодию звонка.", "Change the ringtone.", "device"),
        UiCardSeed("音量[おんりょう]", "おんりょう", "onryou", "Громкость", "Volume", "メディアの音量を調整する。", "Отрегулировать громкость медиа.", "Adjust media volume.", "device"),
        UiCardSeed("充電中[じゅうでんちゅう]", "じゅうでんちゅう", "juudenchuu", "Идёт зарядка", "Charging", "現在、急速充電中です。", "Сейчас идёт быстрая зарядка.", "Currently fast charging.", "device"),
        UiCardSeed("省電力[しょうでんりょく]モード", "しょうでんりょくもーど", "shoudenryoku moodo", "Режим энергосбережения", "Power saving / Low power mode", "残量が少ないので省電力モードにする。", "Мало заряда, включаю энергосбережение.", "Battery is low, enabling power saving mode.", "device", "На iOS: 低電力モード"),
        UiCardSeed("バッテリー残量[ざんりょう]", "ばってりーざんりょう", "batterii zanryou", "Уровень заряда батареи", "Battery percentage", "バッテリー残量が20%になりました。", "Осталось 20% заряда.", "Battery is down to 20%.", "device"),

        // Apps, Storage, Calls & Media
        UiCardSeed("ストレージ", "すとれーじ", "sutoreeji", "Хранилище / Память", "Storage", "ストレージの空き容量を確認する。", "Проверить свободное место в хранилище.", "Check available storage space.", "apps"),
        UiCardSeed("空[あ]き容量[ようりょう]", "あきようりょう", "aki youryou", "Свободное место", "Available space", "空き容量が足りません。", "Недостаточно свободного места.", "Not enough free space.", "apps"),
        UiCardSeed("キャッシュを削除[さくじょ]", "きゃっしゅをさくじょ", "kyasshu o sakujo", "Очистить кэш", "Clear cache", "アプリのキャッシュを削除しました。", "Кэш приложения очищен.", "Cleared the app cache.", "apps"),
        UiCardSeed("強制停止[きょうせいていし]", "きょうせいていし", "kyousei teishi", "Остановить принудительно", "Force stop", "フリーズしたので強制停止する。", "Приложение зависло — останавливаю принудительно.", "App froze, force stopping it.", "apps"),
        UiCardSeed("更新[こうしん]", "こうしん", "koushin", "Обновить / Обновление", "Update", "すべてのアプリを更新する。", "Обновить все приложения.", "Update all apps.", "apps", "Также: アップデート"),
        UiCardSeed("インストール", "いんすとーる", "insutooru", "Установить", "Install", "アプリをインストール中です。", "Идёт установка приложения.", "Installing app.", "apps"),
        UiCardSeed("アンインストール", "あんいんすとーる", "an'insutooru", "Удалить приложение", "Uninstall", "使わないアプリをアンインストールする。", "Удалить ненужное приложение.", "Uninstall unused apps.", "apps"),
        UiCardSeed("権限[けんげん]", "けんげん", "kengen", "Разрешения (приложения)", "Permissions", "アプリの権限を見直す。", "Пересмотреть разрешения приложения.", "Review app permissions.", "apps", "Также: アクセス許可"),
        UiCardSeed("連絡先[れんらくさき]", "れんらくさき", "renrakusaki", "Контакты", "Contacts", "連絡先に新しい番号を追加。", "Добавить новый номер в контакты.", "Add a new number to Contacts.", "apps"),
        UiCardSeed("不在着信[ふざいちゃくしん]", "ふざいちゃくしん", "fuzai chakushin", "Пропущенный вызов", "Missed call", "不在着信が2件あります。", "У вас 2 пропущенных вызова.", "You have 2 missed calls.", "apps"),
        UiCardSeed("留守番電話[るすばんでんわ]", "るすばんでんわ", "rusuban denwa", "Голосовая почта / Автоответчик", "Voicemail", "留守番電話にメッセージがあります。", "На голосовой почте есть сообщение.", "You have a voicemail message.", "apps"),
        UiCardSeed("通話履歴[つうわりれき]", "つうわりれき", "tsuuwa rireki", "История звонков", "Call log / Recents", "通話履歴から折り返す。", "Перезвонить из истории звонков.", "Call back from call history.", "apps"),
        UiCardSeed("画面録画[がめんろくが]", "がめんろくが", "gamen rokuga", "Запись экрана", "Screen recording", "操作手順を画面録画する。", "Записать действия на экране.", "Record the screen steps.", "apps"),
        UiCardSeed("懐中電灯[かいちゅうでんとう]", "かいちゅうでんとう", "kaichuu dentou", "Фонарик", "Flashlight", "暗いので懐中電灯をつける。", "Темно, включаю фонарик.", "Turning on the flashlight.", "apps", "Также: ライト"),

        // Security & Power
        UiCardSeed("暗証番号[あんしょうばんごう]", "あんしょうばんごう", "anshou bangou", "PIN-код / Пароль экрана", "Passcode / PIN", "暗証番号を入力してください。", "Введите PIN-код.", "Enter your passcode.", "security", "Также: パスコード"),
        UiCardSeed("生体認証[せいたいにんしょう]", "せいたいにんしょう", "seitai ninshou", "Биометрическая аутентификация", "Biometrics", "生体認証で素早くロック解除。", "Быстрая разблокировка по биометрии.", "Unlock quickly with biometrics.", "security"),
        UiCardSeed("指紋認証[しもんにんしょう]", "しもんにんしょう", "shimon ninshou", "Разблокировка по отпечатку", "Fingerprint unlock", "指紋認証を登録する。", "Зарегистрировать отпечаток пальца.", "Register your fingerprint.", "security"),
        UiCardSeed("顔認証[かおにんしょう]", "かおにんしょう", "kao ninshou", "Разблокировка по лицу", "Face unlock / Face ID", "顔認証がうまく反応しない。", "Распознавание лица не сработало.", "Face unlock didn't recognize me.", "security"),
        UiCardSeed("ロック解除[かいじょ]", "ろっくかいじょ", "rokku kaijo", "Разблокировать", "Unlock", "上にスワイプしてロック解除。", "Свайпните вверх, чтобы разблокировать.", "Swipe up to unlock.", "security"),
        UiCardSeed("位置情報[いちじょうほう]", "いちじょうほう", "ichi jouhou", "Геолокация / Местоположение", "Location services", "アプリの使用中のみ位置情報を許可。", "Разрешить геолокацию только при использовании.", "Allow location only while using the app.", "security"),
        UiCardSeed("緊急通報[きんきゅうつうほう]", "きんきゅうつうほう", "kinkyuutsuuhou", "Экстренный вызов", "Emergency call", "ロック画面から緊急通報できます。", "С экрана блокировки доступен экстренный вызов.", "Emergency call is available on the lock screen.", "security"),
        UiCardSeed("初期化[しょきか]", "しょきか", "shokika", "Сброс до заводских настроек", "Factory reset", "端末を売る前に初期化する。", "Сбросить устройство перед продажей.", "Factory reset the device before selling.", "security"),
        UiCardSeed("電源[でんげん]を切[き]る", "でんげんをきる", "dengen o kiru", "Выключить питание", "Power off", "ボタンを長押しして電源を切る。", "Удерживайте кнопку, чтобы выключить.", "Hold the button to power off.", "security"),
        UiCardSeed("再起動[さいきどう]", "さいきどう", "saikidou", "Перезагрузить", "Restart / Reboot", "問題が続く場合は再起動してください。", "Если проблема сохраняется, перезагрузите.", "Restart if the issue persists.", "security")
    )

    private val osSeeds = listOf(
        // Desktop, Window Management & Navigation
        UiCardSeed("デスクトップ", "ですくとっぷ", "desukutoppu", "Рабочий стол", "Desktop", "デスクトップにショートカットを置く。", "Положить ярлык на рабочий стол.", "Place a shortcut on the desktop.", "desktop"),
        UiCardSeed("タスクバー", "たすくばー", "tasukubaa", "Панель задач", "Taskbar", "タスクバーにアプリをピン留めする。", "Закрепить приложение на панели задач.", "Pin an app to the taskbar.", "desktop", "На macOS: Dock（ドック）"),
        UiCardSeed("最大化[さいだいか]", "さいだいか", "saidaika", "Развернуть окно", "Maximize", "ウィンドウを最大化する。", "Развернуть окно на весь экран.", "Maximize the window.", "desktop"),
        UiCardSeed("最小化[さいしょうか]", "さいしょうか", "saishouka", "Свернуть окно", "Minimize", "ウィンドウを最小化して隠す。", "Свернуть окно.", "Minimize the window.", "desktop"),
        UiCardSeed("全画面表示[ぜんがめんひょうじ]", "ぜんがめんひょうじ", "zengamen hyouji", "Полноэкранный режим", "Fullscreen", "F11で全画面表示に切り替える。", "F11 переключает полноэкранный режим.", "Press F11 to toggle fullscreen.", "desktop"),
        UiCardSeed("分割画面[ぶんかつがめん]", "ぶんかつがめん", "bunkatsu gamen", "Разделённый экран", "Split screen", "2つのアプリを分割画面で並べる。", "Разместить два окна рядом.", "Place two apps side by side.", "desktop"),
        UiCardSeed("新規[しんき]タブ", "しんきたぶ", "shinki tabu", "Новая вкладка", "New tab", "Ctrl+Tで新規タブを開く。", "Ctrl+T открывает новую вкладку.", "Press Ctrl+T to open a new tab.", "desktop"),
        UiCardSeed("サイドバー", "さいどばー", "saidobaa", "Боковая панель", "Sidebar", "サイドバーを表示・非表示にする。", "Показать или скрыть боковую панель.", "Show or hide the sidebar.", "desktop"),
        UiCardSeed("ツールバー", "つーるばー", "tsuurubaa", "Панель инструментов", "Toolbar", "ツールバーからボタンを選ぶ。", "Выбрать кнопку на панели инструментов.", "Pick a button from the toolbar.", "desktop"),
        UiCardSeed("右[みぎ]クリック", "みぎくりっく", "migi kurikku", "Правый клик (контекстное меню)", "Right-click", "ファイルを右クリックしてメニューを開く。", "Кликните правой кнопкой, чтобы открыть меню.", "Right-click the file to open the menu.", "desktop"),
        UiCardSeed("ショートカット", "しょーとかっと", "shootokatto", "Ярлык / Горячая клавиша", "Shortcut", "キーボードショートカットを覚える。", "Запомнить горячие клавиши.", "Learn keyboard shortcuts.", "desktop"),
        UiCardSeed("スクロール", "すくろーる", "sukurooru", "Прокрутка", "Scroll", "下にスクロールして続きを読む。", "Прокрутите вниз, чтобы читать дальше.", "Scroll down to read more.", "desktop"),
        UiCardSeed("ドラッグ＆ドロップ", "どらっぐあんどどろっぷ", "doraggu ando doroppu", "Перетаскивание", "Drag & drop", "フォルダにドラッグ＆ドロップで移動。", "Перетащите в папку для перемещения.", "Drag and drop into a folder to move.", "desktop"),

        // Files & Folders
        UiCardSeed("フォルダー", "ふぉるだー", "forudaa", "Папка / Каталог", "Folder / Directory", "新しいフォルダーを作成しました。", "Создал новую папку.", "Created a new folder.", "files", "На macOS/вебе часто: フォルダ"),
        UiCardSeed("ゴミ箱[ばこ]", "ごみばこ", "gomibako", "Корзина", "Trash / Recycle Bin", "不要なファイルをゴミ箱に入れる。", "Отправить ненужные файлы в корзину.", "Move unwanted files to the Trash.", "files"),
        UiCardSeed("ゴミ箱[ばこ]を空[から]にする", "ごみばこをからにする", "gomibako o kara ni suru", "Очистить корзину", "Empty Trash / Recycle Bin", "容量を空けるためゴミ箱を空にする。", "Очистить корзину, чтобы освободить место.", "Empty Trash to free up space.", "files"),
        UiCardSeed("ダウンロード", "だうんろーど", "daunroodo", "Загрузки / Скачать", "Downloads", "ダウンロードフォルダーを開く。", "Открыть папку «Загрузки».", "Open the Downloads folder.", "files"),
        UiCardSeed("書類[しょるい] / ドキュメント", "しょるい / どきゅめんと", "shorui / dokyumento", "Документы", "Documents", "書類フォルダーに保存されています。", "Сохранено в папке «Документы».", "Saved in the Documents folder.", "files"),
        UiCardSeed("名前[なまえ]を変更[へんこう]", "なまえをへんこう", "namae o henkou", "Переименовать", "Rename", "ファイルの名前を変更してください。", "Переименуйте файл.", "Rename the file.", "files"),
        UiCardSeed("新規作成[しんきさくせい]", "しんきさくせい", "shinki sakusei", "Создать новый", "Create new", "新規作成でテキストファイルを作る。", "Создать новый текстовый файл.", "Create a new text file.", "files"),
        UiCardSeed("複製[ふくせい]", "ふくせい", "fukusei", "Дублировать / Копировать", "Duplicate", "編集前にファイルを複製しておく。", "Сделать копию файла перед правкой.", "Duplicate the file before editing.", "files"),
        UiCardSeed("移動[いどう]", "いどう", "idou", "Переместить", "Move", "別のドライブへ移動する。", "Переместить на другой диск.", "Move to another drive.", "files"),
        UiCardSeed("圧縮[あっしゅく]", "あっしゅく", "asshuku", "Сжать / Архивировать", "Compress / ZIP", "フォルダーをZIP形式で圧縮する。", "Сжать папку в ZIP-архив.", "Compress the folder as ZIP.", "files"),
        UiCardSeed("展開[てんかい] / 解凍[かいとう]", "てんかい / かいとう", "tenkai / kaitou", "Распаковать / Извлечь", "Extract / Unzip", "すべてのファイルを展開する。", "Распаковать все файлы.", "Extract all files.", "files"),
        UiCardSeed("並[なら]べ替[か]え", "ならべかえ", "narabekae", "Сортировать по", "Sort by", "更新日時で並べ替える。", "Отсортировать по дате изменения.", "Sort by date modified.", "files"),
        UiCardSeed("更新日時[こうしんにちじ]", "こうしんにちじ", "koushin nichiji", "Дата изменения", "Date modified", "更新日時が新しい順に表示。", "Показать от новых к старым.", "Show newest modified first.", "files"),
        UiCardSeed("拡張子[かくちょうし]", "かくちょうし", "kakuchoushi", "Расширение файла", "File extension", "ファイル名の拡張子を表示する。", "Показывать расширения файлов.", "Show file name extensions.", "files"),
        UiCardSeed("隠[かく]しファイル", "かくしふぁいる", "kakushi fairu", "Скрытый файл", "Hidden file", "隠しファイルを表示する設定。", "Настройка отображения скрытых файлов.", "Setting to show hidden files.", "files"),
        UiCardSeed("読[よ]み取[と]り専用[せんよう]", "よみとりせんよう", "yomitori sen'you", "Только для чтения", "Read-only", "このファイルは読み取り専用です。", "Этот файл доступен только для чтения.", "This file is read-only.", "files"),
        UiCardSeed("プロパティ", "ぷろぱてぃ", "puropathi", "Свойства (файла)", "Properties", "プロパティでファイルサイズを確認。", "Проверить размер в свойствах.", "Check file size in Properties.", "files", "На macOS: 情報を見る"),
        UiCardSeed("上書[うわ]き保存[ほぞん]", "うわがきほぞん", "uwagaki hozon", "Сохранить (перезаписать)", "Save / Overwrite", "Ctrl+Sで上書き保存する。", "Ctrl+S сохраняет изменения.", "Press Ctrl+S to save.", "files"),
        UiCardSeed("名前[なまえ]を付[つ]けて保存[ほぞん]", "なまえをつけてほぞん", "namae o tsukete hozon", "Сохранить как…", "Save As…", "名前を付けてPDFで保存。", "Сохранить как PDF.", "Save As PDF.", "files"),
        UiCardSeed("印刷[いんさつ]", "いんさつ", "insatsu", "Печать", "Print", "プリンターを選んで印刷する。", "Выберите принтер и распечатайте.", "Select a printer and print.", "files"),
        UiCardSeed("取[と]り出[だ]し", "とりだし", "toridashi", "Извлечь (флешку/диск)", "Eject", "USBメモリを安全に取り出す。", "Безопасно извлечь USB-накопитель.", "Safely eject the USB drive.", "files"),
        UiCardSeed("外付[そとづ]けドライブ", "そとづけどらいぶ", "sotozuke doraibu", "Внешний диск", "External drive", "外付けドライブにバックアップを取る。", "Сделать резервную копию на внешний диск.", "Back up to an external drive.", "files"),

        // Power & Processes
        UiCardSeed("シャットダウン", "しゃっとだうん", "shattodaun", "Завершение работы", "Shut down", "作業後にPCをシャットダウンする。", "Выключить ПК после работы.", "Shut down the PC after work.", "power", "На macOS: システム終了"),
        UiCardSeed("スリープ", "すりーぷ", "suriipu", "Спящий режим", "Sleep", "離席するときはスリープにする。", "Переводить в спящий режим, когда отхожу.", "Put the computer to sleep when away.", "power"),
        UiCardSeed("休止状態[きゅうしじょうたい]", "きゅうしじょうたい", "kyuushi joutai", "Гибернация", "Hibernate", "休止状態では電力をほぼ使いません。", "В гибернации почти не тратится энергия.", "Hibernate uses almost no power.", "power"),
        UiCardSeed("ユーザーを切[き]り替[か]える", "ゆーざーをきりかえる", "yuuzaa o kirikaeru", "Сменить пользователя", "Switch user", "別のアカウントに切り替える。", "Переключиться на другую учётную запись.", "Switch to another user account.", "power"),
        UiCardSeed("管理者権限[かんりしゃけんげん]", "かんりしゃけんげん", "kanrisha kengen", "Права администратора", "Administrator privileges", "管理者権限で実行してください。", "Запустите от имени администратора.", "Run as administrator.", "power"),
        UiCardSeed("タスクマネージャー", "たすくまねーじゃー", "tasuku maneejaa", "Диспетчер задач", "Task Manager", "タスクマネージャーでメモリ使用量を見る。", "Посмотреть память в диспетчере задач.", "Check memory usage in Task Manager.", "power", "На macOS: アクティビティモニタ"),
        UiCardSeed("強制終了[きょうせいしゅうりょう]", "きょうせいしゅうりょう", "kyousei shuuryou", "Принудительно завершить", "Force quit / End task", "応答しないアプリを強制終了する。", "Принудительно закрыть зависшую программу.", "Force quit an unresponsive app.", "power"),
        UiCardSeed("応答[おうとう]なし", "おうとうなし", "outou nashi", "Не отвечает (зависло)", "Not responding", "プログラムが応答なしになっています。", "Программа перестала отвечать.", "The program is not responding.", "power"),
        UiCardSeed("起動[きどう]", "きどう", "kidou", "Запуск / Загрузка ОС", "Startup / Boot / Launch", "PCの起動がとても速くなった。", "ПК стал запускаться намного быстрее.", "The PC boots much faster now.", "power"),
        UiCardSeed("サインイン / サインアウト", "さいんいん / さいんあうと", "sain'in / sain'auto", "Вход / Выход из системы", "Sign in / Sign out", "Microsoftアカウントでサインイン。", "Войти через аккаунт Microsoft.", "Sign in with your account.", "power", "Также: ログイン / ログアウト"),

        // System Settings, Network & Hardware
        UiCardSeed("システム設定[せってい]", "しすてむせってい", "shisutemu settei", "Параметры системы", "System Settings", "システム設定から表示言語を変更。", "Изменить язык в параметрах системы.", "Change display language in System Settings.", "system", "Также: コントロールパネル"),
        UiCardSeed("ディスプレイ", "でぃすぷれい", "disupurei", "Экран / Дисплей", "Display", "外部ディスプレイを接続しました。", "Подключил внешний монитор.", "Connected an external display.", "system"),
        UiCardSeed("解像度[かいぞうど]", "かいぞうど", "kaizoudo", "Разрешение экрана", "Resolution", "推奨の解像度に設定する。", "Выбрать рекомендуемое разрешение.", "Set to the recommended resolution.", "system"),
        UiCardSeed("拡大[かくだい]・縮小[しゅくしょう]", "かくだい・しゅくしょう", "kakudai shukushou", "Масштаб интерфейса", "Scaling", "表示倍率を125%にする。", "Установить масштаб 125%.", "Set display scaling to 125%.", "system"),
        UiCardSeed("出力[しゅつりょく]デバイス", "しゅつりょくでばいす", "shutsuryoku debaisu", "Устройство вывода (звука)", "Output device", "ヘッドフォンを出力デバイスに選ぶ。", "Выбрать наушники устройством вывода.", "Choose headphones as the output device.", "system"),
        UiCardSeed("入力[にゅうりょく]デバイス", "にゅうりょくでばいす", "nyuuryoku debaisu", "Устройство ввода", "Input device", "マイクが入力デバイスに設定されている。", "Микрофон выбран устройством ввода.", "Microphone is set as the input device.", "system"),
        UiCardSeed("入力方式[にゅうりょくほうしき]", "にゅうりょくほうしき", "nyuuryoku houshiki", "Способ ввода / Раскладка (IME)", "Input method / IME", "日本語の入力方式を追加する。", "Добавить японский способ ввода.", "Add a Japanese input method.", "system"),
        UiCardSeed("言語[げんご]と地域[ちいき]", "げんごとちいき", "gengo to chiiki", "Язык и регион", "Language & Region", "言語と地域で日本語を優先する。", "Поставить японский первым в «Язык и регион».", "Prioritize Japanese in Language & Region.", "system"),
        UiCardSeed("日付[ひづけ]と時刻[じこく]", "ひづけとじこく", "hizuke to jikoku", "Дата и время", "Date & Time", "時刻を自動的に設定する。", "Устанавливать время автоматически.", "Set time automatically.", "system"),
        UiCardSeed("タイムゾーン", "たいむぞーん", "taimuzoon", "Часовой пояс", "Time zone", "タイムゾーンを東京に変更。", "Сменить часовой пояс на Токио.", "Change time zone to Tokyo.", "system"),
        UiCardSeed("有線[ゆうせん]LAN", "ゆうせんらん", "yuusen ran", "Проводная сеть (Ethernet)", "Ethernet", "有線LANで接続すると安定する。", "Через кабель соединение стабильнее.", "Ethernet gives a steadier connection.", "system", "Также: イーサネット"),
        UiCardSeed("ファイアウォール", "ふぁいあうぉーる", "faiawooru", "Брандмауэр / Файрвол", "Firewall", "ファイアウォールが通信をブロック。", "Брандмауэр заблокировал соединение.", "Firewall blocked the connection.", "system"),
        UiCardSeed("ドライバー", "どらいばー", "doraibaa", "Драйвер", "Driver", "グラフィックドライバーを更新する。", "Обновить видеодрайвер.", "Update the graphics driver.", "system"),
        UiCardSeed("バックアップ", "ばっくあっぷ", "bakkuappu", "Резервная копия", "Backup", "定期的にバックアップを取る。", "Регулярно делать резервные копии.", "Create backups regularly.", "system"),
        UiCardSeed("復元[ふくげん]", "ふくげん", "fukugen", "Восстановление", "Restore", "バックアップからデータを復元する。", "Восстановить данные из копии.", "Restore data from backup.", "system"),
        UiCardSeed("暗号化[あんごうか]", "あんごうか", "angouka", "Шифрование", "Encryption", "ドライブを暗号化して保護する。", "Зашифровать диск для защиты.", "Encrypt the drive for protection.", "system"),
        UiCardSeed("二段階認証[にだんかいにんしょう]", "にだんかいにんしょう", "nidankai ninshou", "Двухфакторная аутентификация", "Two-factor authentication (2FA)", "二段階認証を有効にする。", "Включить двухфакторную аутентификацию.", "Enable two-factor authentication.", "system"),

        // System Dialogs & Status Messages
        UiCardSeed("適用[てきよう]", "てきよう", "tekiyou", "Применить", "Apply", "設定を変更して「適用」を押す。", "Измените настройки и нажмите «Применить».", "Change settings and click Apply.", "dialogs"),
        UiCardSeed("既定[きてい]", "きてい", "kitei", "По умолчанию", "Default", "既定のブラウザーに設定する。", "Сделать браузером по умолчанию.", "Set as default browser.", "dialogs", "Также: デフォルト"),
        UiCardSeed("詳細設定[しょうさいせってい]", "しょうさいせってい", "shousai settei", "Дополнительные настройки", "Advanced settings", "詳細設定は慎重に変更してください。", "Меняйте дополнительные параметры осторожно.", "Change advanced settings carefully.", "dialogs"),
        UiCardSeed("環境設定[かんきょうせってい]", "かんきょうせってい", "kankyou settei", "Параметры / Настройки приложения", "Preferences", "アプリの環境設定を開く。", "Открыть настройки приложения.", "Open app preferences.", "dialogs"),
        UiCardSeed("読[よ]み込[こ]み中[ちゅう]", "よみこみちゅう", "yomikomichuu", "Загрузка…", "Loading…", "データを読み込み中です。", "Идёт загрузка данных.", "Loading data.", "dialogs"),
        UiCardSeed("処理中[しょりちゅう]", "しょりちゅう", "shorichuu", "Выполняется обработка…", "Processing…", "処理中です。しばらくお待ちください。", "Идёт обработка, подождите.", "Processing, please wait.", "dialogs"),
        UiCardSeed("エラーが発生[はっせい]しました", "えらーがはっせいしました", "eraa ga hassei shimashita", "Произошла ошибка", "An error occurred", "不明なエラーが発生しました。", "Произошла неизвестная ошибка.", "An unknown error occurred.", "dialogs"),
        UiCardSeed("アクセスが拒否[きょひ]されました", "あくせすがきょひされました", "akusesu ga kyohi saremashita", "Доступ запрещён", "Access denied", "権限がないためアクセスが拒否されました。", "Доступ запрещён из-за нехватки прав.", "Access denied due to insufficient permissions.", "dialogs"),
        UiCardSeed("見[み]つかりませんでした", "みつかりませんでした", "mitsukarimasen deshita", "Не найдено", "Not found", "ファイルが見つかりませんでした。", "Файл не найден.", "File not found.", "dialogs"),
        UiCardSeed("変更[へんこう]を保存[ほぞん]しますか？", "へんこうをほぞんしますか", "henkou o hozon shimasu ka", "Сохранить изменения?", "Do you want to save changes?", "閉じる前に変更を保存しますか？", "Сохранить изменения перед закрытием?", "Save changes before closing?", "dialogs"),
        UiCardSeed("今[いま]すぐ再起動[さいきどう]", "いますぐさいきどう", "ima sugu saikidou", "Перезагрузить сейчас", "Restart now", "更新を適用するため今すぐ再起動。", "Перезагрузить сейчас для обновления.", "Restart now to apply the update.", "dialogs"),
        UiCardSeed("後[あと]で", "あとで", "ato de", "Позже", "Later", "更新は後で通知する。", "Напомнить об обновлении позже.", "Remind me to update later.", "dialogs"),
        UiCardSeed("バージョン情報[じょうほう]", "ばーじょんじょうほう", "baajon jouhou", "О программе / Версия", "About / Version info", "ヘルプからバージョン情報を確認。", "Проверить версию в разделе «Справка».", "Check version info from Help.", "dialogs")
    )
}
