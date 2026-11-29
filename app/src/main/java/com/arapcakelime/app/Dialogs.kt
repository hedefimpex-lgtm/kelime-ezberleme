package com.arapcakelime.app

/** Kullanıcının verebileceği örnek cevap. keys: hepsi geçerse cevap doğru sayılır (normalize edilmiş). */
data class Reply(val text: String, val tr: String, val keys: List<String> = emptyList())

/** Partnerin söylediği cümle ve beklenen cevaplar. {name} partnerin adıyla değişir. */
data class Turn(val partner: String, val partnerTr: String, val replies: List<Reply>)

data class Scenario(val id: String, val title: String, val arabic: Boolean, val turns: List<Turn>)

object Dialogs {

    private fun r(text: String, tr: String, vararg keys: String) = Reply(text, tr, keys.toList())

    val english: List<Scenario> = listOf(
        Scenario("en_tanisma", "Tanışma", false, listOf(
            Turn("Hi! I'm {name}. What's your name?", "Merhaba! Ben {name}. Adın ne?", listOf(
                r("My name is Ali.", "Benim adım Ali.", "my name is"),
                r("I'm Ali. Nice to meet you.", "Ben Ali. Tanıştığıma memnun oldum.", "i am"))),
            Turn("Nice to meet you! Where are you from?", "Tanıştığıma memnun oldum! Nerelisin?", listOf(
                r("I'm from Turkey.", "Türkiye'denim.", "from"),
                r("I come from Istanbul.", "İstanbul'dan geliyorum.", "from"))),
            Turn("Oh, Turkey is beautiful! What do you do?", "Türkiye çok güzel! Ne iş yapıyorsun?", listOf(
                r("I'm a student.", "Öğrenciyim.", "i am a"),
                r("I'm a teacher.", "Öğretmenim.", "i am a"),
                r("I work in an office.", "Bir ofiste çalışıyorum.", "i work"))),
            Turn("That sounds interesting. Do you like learning English?", "Kulağa ilginç geliyor. İngilizce öğrenmeyi seviyor musun?", listOf(
                r("Yes, I love it.", "Evet, çok seviyorum.", "yes"),
                r("Yes, but it is a little difficult.", "Evet, ama biraz zor.", "yes"),
                r("Not really.", "Pek sayılmaz.", "not"))),
            Turn("Great! It was nice talking to you. See you later!", "Harika! Seninle konuşmak güzeldi. Sonra görüşürüz!", listOf(
                r("See you later!", "Sonra görüşürüz!", "see you"),
                r("Goodbye, have a nice day!", "Hoşça kal, iyi günler!", "bye")))
        )),
        Scenario("en_kafe", "Kafede sipariş", false, listOf(
            Turn("Good morning! What can I get for you?", "Günaydın! Size ne verebilirim?", listOf(
                r("Can I have a coffee, please?", "Bir kahve alabilir miyim lütfen?", "coffee"),
                r("I would like a tea, please.", "Bir çay istiyorum lütfen.", "tea"))),
            Turn("Sure. Small, medium or large?", "Tabii. Küçük, orta mı, büyük mü?", listOf(
                r("Medium, please.", "Orta lütfen.", "medium"),
                r("A large one, please.", "Büyük olsun lütfen.", "large"),
                r("Small, please.", "Küçük lütfen.", "small"))),
            Turn("Would you like something to eat?", "Yiyecek bir şey ister misiniz?", listOf(
                r("Yes, a sandwich, please.", "Evet, bir sandviç lütfen.", "yes"),
                r("No, thank you.", "Hayır, teşekkürler.", "no"))),
            Turn("For here or to go?", "Burada mı, yanınıza mı?", listOf(
                r("For here, please.", "Burada lütfen.", "here"),
                r("To go, please.", "Paket lütfen.", "to go"))),
            Turn("That's five dollars, please.", "Beş dolar lütfen.", listOf(
                r("Here you are.", "Buyurun.", "here you"),
                r("Can I pay by card?", "Kartla ödeyebilir miyim?", "card"))),
            Turn("Thank you! Have a nice day.", "Teşekkürler! İyi günler.", listOf(
                r("Thanks, you too!", "Teşekkürler, size de!", "you too"),
                r("Thank you, goodbye!", "Teşekkürler, hoşça kalın!", "thank")))
        )),
        Scenario("en_yol", "Yol sorma", false, listOf(
            Turn("Hello! You look lost. Can I help you?", "Merhaba! Kaybolmuş gibisin. Yardım edebilir miyim?", listOf(
                r("Yes, please. Where is the train station?", "Evet lütfen. Tren istasyonu nerede?", "station"),
                r("Excuse me, how can I get to the museum?", "Affedersiniz, müzeye nasıl gidebilirim?", "museum"))),
            Turn("Go straight ahead and turn left at the traffic lights.", "Dümdüz gidin ve trafik ışıklarından sola dönün.", listOf(
                r("Turn left at the lights?", "Işıklardan sola mı?", "left"),
                r("Sorry, can you say that again?", "Pardon, tekrar söyler misiniz?", "again"))),
            Turn("Yes, exactly. Then walk for about five minutes.", "Evet, aynen. Sonra yaklaşık beş dakika yürüyün.", listOf(
                r("Is it far from here?", "Buradan uzak mı?", "far"),
                r("How long does it take?", "Ne kadar sürer?", "how long"))),
            Turn("No, it's not far. It's next to a big park.", "Hayır, uzak değil. Büyük bir parkın yanında.", listOf(
                r("Great, thank you very much!", "Harika, çok teşekkür ederim!", "thank"),
                r("Thanks for your help.", "Yardımınız için teşekkürler.", "thank"))),
            Turn("You're welcome. Enjoy your day!", "Rica ederim. Gününüzün tadını çıkarın!", listOf(
                r("You too, goodbye!", "Size de, hoşça kalın!", "bye"),
                r("Thanks, bye!", "Teşekkürler, görüşürüz!", "bye")))
        )),
        Scenario("en_alisveris", "Alışveriş", false, listOf(
            Turn("Hi there! Are you looking for something?", "Merhaba! Bir şey mi arıyorsunuz?", listOf(
                r("Yes, I'm looking for a jacket.", "Evet, bir ceket arıyorum.", "looking for"),
                r("I'm just looking, thanks.", "Sadece bakıyorum, teşekkürler.", "just looking"))),
            Turn("What size do you need?", "Hangi bedene ihtiyacınız var?", listOf(
                r("Medium, please.", "Orta beden lütfen.", "medium"),
                r("I need a large.", "Büyük beden lazım.", "large"))),
            Turn("How about this blue one?", "Şu mavi olana ne dersiniz?", listOf(
                r("I like it. Can I try it on?", "Beğendim. Deneyebilir miyim?", "try"),
                r("Do you have it in black?", "Siyahı var mı?", "black"))),
            Turn("Of course. The fitting room is over there.", "Tabii ki. Deneme kabini şurada.", listOf(
                r("How much is it?", "Ne kadar?", "how much"),
                r("Thank you.", "Teşekkür ederim.", "thank"))),
            Turn("It's forty dollars. It's on sale today.", "Kırk dolar. Bugün indirimde.", listOf(
                r("Great, I'll take it.", "Harika, alıyorum.", "take it"),
                r("That's a bit expensive.", "Biraz pahalı.", "expensive"))),
            Turn("Perfect. Cash or card?", "Mükemmel. Nakit mi, kart mı?", listOf(
                r("Card, please.", "Kart lütfen.", "card"),
                r("Cash, please.", "Nakit lütfen.", "cash")))
        )),
        Scenario("en_otel", "Otelde", false, listOf(
            Turn("Good evening, welcome to our hotel. How can I help you?", "İyi akşamlar, otelimize hoş geldiniz. Size nasıl yardımcı olabilirim?", listOf(
                r("I have a reservation.", "Rezervasyonum var.", "reservation"),
                r("Do you have a room for tonight?", "Bu gece için boş odanız var mı?", "room"))),
            Turn("Can I have your name, please?", "Adınızı alabilir miyim lütfen?", listOf(
                r("My name is Ali Yılmaz.", "Adım Ali Yılmaz.", "my name is"),
                r("It's under Ali Yılmaz.", "Ali Yılmaz adına.", "under"))),
            Turn("Thank you. How many nights will you stay?", "Teşekkürler. Kaç gece kalacaksınız?", listOf(
                r("Three nights.", "Üç gece.", "night"),
                r("Just one night.", "Sadece bir gece.", "night"))),
            Turn("Here is your key. Your room is on the second floor.", "İşte anahtarınız. Odanız ikinci katta.", listOf(
                r("What time is breakfast?", "Kahvaltı saat kaçta?", "breakfast"),
                r("Is there free internet?", "Ücretsiz internet var mı?", "internet"))),
            Turn("Breakfast is from seven to ten in the morning.", "Kahvaltı sabah yediden ona kadar.", listOf(
                r("Thank you very much.", "Çok teşekkür ederim.", "thank"),
                r("Great, thanks!", "Harika, teşekkürler!", "thank")))
        )),
        Scenario("en_doktor", "Doktorda", false, listOf(
            Turn("Hello, please sit down. What seems to be the problem?", "Merhaba, lütfen oturun. Sorun nedir?", listOf(
                r("I have a headache.", "Başım ağrıyor.", "headache"),
                r("I don't feel well.", "Kendimi iyi hissetmiyorum.", "feel"))),
            Turn("I see. How long have you had it?", "Anlıyorum. Ne zamandır böyle?", listOf(
                r("For two days.", "İki gündür.", "days"),
                r("Since yesterday.", "Dünden beri.", "yesterday"))),
            Turn("Do you have a fever?", "Ateşiniz var mı?", listOf(
                r("Yes, a little.", "Evet, biraz.", "yes"),
                r("No, I don't.", "Hayır, yok.", "no"))),
            Turn("Okay. Drink plenty of water and get some rest.", "Tamam. Bol su için ve biraz dinlenin.", listOf(
                r("Do I need any medicine?", "İlaca ihtiyacım var mı?", "medicine"),
                r("Okay, I will.", "Tamam, öyle yapacağım.", "will"))),
            Turn("Take one of these tablets twice a day. Get well soon!", "Bu tabletlerden günde iki kez bir tane alın. Geçmiş olsun!", listOf(
                r("Thank you, doctor.", "Teşekkürler doktor.", "thank"),
                r("Thanks, goodbye.", "Teşekkürler, hoşça kalın.", "thank")))
        ))
    )

    val arabic: List<Scenario> = listOf(
        Scenario("ar_tanisma", "Tanışma", true, listOf(
            Turn("السَّلَامُ عَلَيْكُمْ! اِسْمِي {name}. مَا اسْمُكَ؟", "Selamünaleyküm! Benim adım {name}. Senin adın ne?", listOf(
                r("وَعَلَيْكُمُ السَّلَامُ! اِسْمِي عَلِيٌّ.", "Aleykümselam! Benim adım Ali.", "اسمي"),
                r("أَنَا عَلِيٌّ.", "Ben Ali'yim.", "انا"))),
            Turn("تَشَرَّفْنَا! مِنْ أَيْنَ أَنْتَ؟", "Memnun oldum! Nerelisin?", listOf(
                r("أَنَا مِنْ تُرْكِيَا.", "Türkiye'denim.", "من"),
                r("أَنَا مِنْ إِسْطَنْبُولَ.", "İstanbul'danım.", "من"))),
            Turn("مَا شَاءَ اللَّهُ! مَاذَا تَعْمَلُ؟", "Maşallah! Ne iş yapıyorsun?", listOf(
                r("أَنَا طَالِبٌ.", "Öğrenciyim.", "طالب"),
                r("أَنَا مُعَلِّمٌ.", "Öğretmenim.", "معلم"),
                r("أَعْمَلُ فِي شَرِكَةٍ.", "Bir şirkette çalışıyorum.", "اعمل"))),
            Turn("هَلْ تُحِبُّ اللُّغَةَ الْعَرَبِيَّةَ؟", "Arapçayı seviyor musun?", listOf(
                r("نَعَمْ، أُحِبُّهَا كَثِيرًا.", "Evet, onu çok seviyorum.", "نعم"),
                r("نَعَمْ، وَلَكِنَّهَا صَعْبَةٌ قَلِيلًا.", "Evet, ama biraz zor.", "نعم"))),
            Turn("فُرْصَةٌ سَعِيدَةٌ! مَعَ السَّلَامَةِ.", "Tanıştığımıza sevindim! Hoşça kal.", listOf(
                r("وَأَنَا أَسْعَدُ! مَعَ السَّلَامَةِ.", "Ben daha çok sevindim! Hoşça kal.", "السلامه"),
                r("إِلَى اللِّقَاءِ.", "Görüşmek üzere.", "اللقاء")))
        )),
        Scenario("ar_hal", "Hâl hatır sorma", true, listOf(
            Turn("صَبَاحَ الْخَيْرِ!", "Günaydın!", listOf(
                r("صَبَاحَ النُّورِ!", "Günaydın! (cevap)", "النور"),
                r("صَبَاحَ الْخَيْرِ!", "Günaydın!", "صباح"))),
            Turn("كَيْفَ حَالُكَ الْيَوْمَ؟", "Bugün nasılsın?", listOf(
                r("الْحَمْدُ لِلَّهِ، بِخَيْرٍ.", "Elhamdülillah, iyiyim.", "الحمد"),
                r("أَنَا بِخَيْرٍ، شُكْرًا. وَأَنْتَ؟", "İyiyim, teşekkürler. Ya sen?", "بخير"))),
            Turn("أَنَا بِخَيْرٍ أَيْضًا. كَيْفَ الْعَائِلَةُ؟", "Ben de iyiyim. Aile nasıl?", listOf(
                r("كُلُّهُمْ بِخَيْرٍ، الْحَمْدُ لِلَّهِ.", "Hepsi iyi, elhamdülillah.", "بخير"),
                r("بِخَيْرٍ، شُكْرًا لَكَ.", "İyiler, teşekkür ederim.", "بخير"))),
            Turn("مَاذَا سَتَفْعَلُ الْيَوْمَ؟", "Bugün ne yapacaksın?", listOf(
                r("سَأَذْهَبُ إِلَى الْعَمَلِ.", "İşe gideceğim.", "العمل"),
                r("سَأَدْرُسُ فِي الْبَيْتِ.", "Evde ders çalışacağım.", "سادرس"))),
            Turn("بِالتَّوْفِيقِ! أَرَاكَ لَاحِقًا.", "Başarılar! Sonra görüşürüz.", listOf(
                r("شُكْرًا، إِلَى اللِّقَاءِ.", "Teşekkürler, görüşmek üzere.", "شكرا"),
                r("إِنْ شَاءَ اللَّهُ.", "İnşallah.", "شاء")))
        )),
        Scenario("ar_yol", "Yol sorma", true, listOf(
            Turn("مَرْحَبًا! هَلْ تَحْتَاجُ إِلَى مُسَاعَدَةٍ؟", "Merhaba! Yardıma ihtiyacın var mı?", listOf(
                r("نَعَمْ، أَيْنَ الْمَسْجِدُ؟", "Evet, cami nerede?", "المسجد"),
                r("مِنْ فَضْلِكَ، أَيْنَ الْفُنْدُقُ؟", "Lütfen, otel nerede?", "الفندق"))),
            Turn("اِذْهَبْ مُسْتَقِيمًا، ثُمَّ خُذْ أَوَّلَ شَارِعٍ عَلَى الْيَمِينِ.", "Dümdüz git, sonra sağdaki ilk sokağa sap.", listOf(
                r("عَلَى الْيَمِينِ؟", "Sağda mı?", "اليمين"),
                r("مِنْ فَضْلِكَ، أَعِدْ مَرَّةً أُخْرَى.", "Lütfen bir kez daha tekrarla.", "اعد"))),
            Turn("نَعَمْ. هُوَ بِجَانِبِ الْمَدْرَسَةِ.", "Evet. Okulun yanında.", listOf(
                r("هَلْ هُوَ بَعِيدٌ؟", "Uzak mı?", "بعيد"),
                r("كَمْ دَقِيقَةً مَشْيًا؟", "Yürüyerek kaç dakika?", "دقيقه"))),
            Turn("لَا، لَيْسَ بَعِيدًا. خَمْسُ دَقَائِقَ فَقَطْ.", "Hayır, uzak değil. Sadece beş dakika.", listOf(
                r("شُكْرًا جَزِيلًا!", "Çok teşekkürler!", "شكرا"),
                r("جَزَاكَ اللَّهُ خَيْرًا.", "Allah razı olsun.", "جزاك"))),
            Turn("عَفْوًا. فِي أَمَانِ اللَّهِ.", "Rica ederim. Allah'a emanet ol.", listOf(
                r("مَعَ السَّلَامَةِ.", "Hoşça kal.", "السلامه"),
                r("فِي أَمَانِ اللَّهِ.", "Allah'a emanet ol.", "امان")))
        )),
        Scenario("ar_carsi", "Çarşıda alışveriş", true, listOf(
            Turn("أَهْلًا وَسَهْلًا! مَاذَا تُرِيدُ؟", "Hoş geldin! Ne istiyorsun?", listOf(
                r("أُرِيدُ كِيلُو تُفَّاحٍ، مِنْ فَضْلِكَ.", "Bir kilo elma istiyorum, lütfen.", "تفاح"),
                r("أُرِيدُ خُبْزًا.", "Ekmek istiyorum.", "خبز"))),
            Turn("تَفَضَّلْ. هَلْ تُرِيدُ شَيْئًا آخَرَ؟", "Buyur. Başka bir şey ister misin?", listOf(
                r("نَعَمْ، وَقَلِيلًا مِنَ التَّمْرِ.", "Evet, biraz da hurma.", "التمر"),
                r("لَا، شُكْرًا.", "Hayır, teşekkürler.", "لا"))),
            Turn("حَسَنًا. هَلْ هَذَا كُلُّ شَيْءٍ؟", "Peki. Hepsi bu mu?", listOf(
                r("نَعَمْ. بِكَمْ هَذَا؟", "Evet. Bu ne kadar?", "بكم"),
                r("كَمِ الثَّمَنُ؟", "Fiyatı ne kadar?", "الثمن"))),
            Turn("عَشَرَةُ رِيَالَاتٍ.", "On riyal.", listOf(
                r("هَذَا غَالٍ قَلِيلًا.", "Bu biraz pahalı.", "غال"),
                r("تَفَضَّلْ.", "Buyur.", "تفضل"))),
            Turn("حَسَنًا، ثَمَانِيَةُ رِيَالَاتٍ فَقَطْ لَكَ.", "Peki, senin için sadece sekiz riyal.", listOf(
                r("شُكْرًا، تَفَضَّلْ.", "Teşekkürler, buyur.", "شكرا"),
                r("مُمْتَازٌ، شُكْرًا لَكَ.", "Harika, teşekkür ederim.", "شكرا"))),
            Turn("بَارَكَ اللَّهُ فِيكَ.", "Allah bereket versin.", listOf(
                r("وَفِيكَ بَارَكَ اللَّهُ.", "Sana da bereket versin.", "بارك"),
                r("مَعَ السَّلَامَةِ.", "Hoşça kal.", "السلامه")))
        )),
        Scenario("ar_restoran", "Restoranda", true, listOf(
            Turn("مَسَاءَ الْخَيْرِ! تَفَضَّلْ بِالْجُلُوسِ.", "İyi akşamlar! Buyur otur.", listOf(
                r("مَسَاءَ النُّورِ. شُكْرًا.", "İyi akşamlar. Teşekkürler.", "مساء"),
                r("شُكْرًا لَكَ.", "Teşekkür ederim.", "شكرا"))),
            Turn("مَاذَا تُحِبُّ أَنْ تَأْكُلَ؟", "Ne yemek istersin?", listOf(
                r("أُرِيدُ دَجَاجًا وَأَرُزًّا.", "Tavuk ve pilav istiyorum.", "دجاج"),
                r("مَا هُوَ طَبَقُ الْيَوْمِ؟", "Günün yemeği ne?", "طبق"))),
            Turn("وَمَاذَا تَشْرَبُ؟", "Ne içersin?", listOf(
                r("مَاءً، مِنْ فَضْلِكَ.", "Su, lütfen.", "ماء"),
                r("عَصِيرَ بُرْتُقَالٍ.", "Portakal suyu.", "عصير"),
                r("شَايًا، مِنْ فَضْلِكَ.", "Çay, lütfen.", "شاي"))),
            Turn("هَلْ تُرِيدُ حَلْوَى بَعْدَ الطَّعَامِ؟", "Yemekten sonra tatlı ister misin?", listOf(
                r("نَعَمْ، مِنْ فَضْلِكَ.", "Evet, lütfen.", "نعم"),
                r("لَا، شُكْرًا. الْحِسَابُ مِنْ فَضْلِكَ.", "Hayır, teşekkürler. Hesap lütfen.", "الحساب"))),
            Turn("بِالْهَنَاءِ وَالشِّفَاءِ!", "Afiyet olsun!", listOf(
                r("شُكْرًا، الطَّعَامُ لَذِيذٌ.", "Teşekkürler, yemek lezzetli.", "لذيذ"),
                r("سَلِمَتْ يَدَاكَ.", "Elinize sağlık.", "سلمت")))
        )),
        Scenario("ar_aile", "Aile", true, listOf(
            Turn("هَلْ عِنْدَكَ إِخْوَةٌ؟", "Kardeşlerin var mı?", listOf(
                r("نَعَمْ، عِنْدِي أَخٌ وَأُخْتٌ.", "Evet, bir erkek ve bir kız kardeşim var.", "عندي"),
                r("لَا، لَيْسَ عِنْدِي إِخْوَةٌ.", "Hayır, kardeşim yok.", "ليس"))),
            Turn("أَيْنَ تَسْكُنُ عَائِلَتُكَ؟", "Ailen nerede oturuyor?", listOf(
                r("تَسْكُنُ عَائِلَتِي فِي أَنْقَرَةَ.", "Ailem Ankara'da oturuyor.", "تسكن"),
                r("نَسْكُنُ فِي إِسْطَنْبُولَ.", "İstanbul'da oturuyoruz.", "نسكن"))),
            Turn("مَاذَا يَعْمَلُ أَبُوكَ؟", "Baban ne iş yapıyor?", listOf(
                r("أَبِي مُهَنْدِسٌ.", "Babam mühendis.", "ابي"),
                r("أَبِي يَعْمَلُ فِي مَتْجَرٍ.", "Babam bir mağazada çalışıyor.", "ابي"))),
            Turn("وَهَلْ أَنْتَ مُتَزَوِّجٌ؟", "Peki evli misin?", listOf(
                r("نَعَمْ، أَنَا مُتَزَوِّجٌ.", "Evet, evliyim.", "نعم"),
                r("لَا، لَسْتُ مُتَزَوِّجًا.", "Hayır, evli değilim.", "لست"))),
            Turn("حَفِظَ اللَّهُ عَائِلَتَكَ!", "Allah aileni korusun!", listOf(
                r("آمِينَ، وَعَائِلَتَكَ أَيْضًا.", "Amin, seninkini de.", "امين"),
                r("شُكْرًا جَزِيلًا.", "Çok teşekkürler.", "شكرا")))
        ))
    )

    fun byId(id: String): Scenario? = (english + arabic).firstOrNull { it.id == id }

    // ---------- Cevap kontrolü ----------

    private val harakat = Regex("[\\u064B-\\u0652\\u0670\\u0640]")

    fun normalize(s: String, arabic: Boolean): String {
        var t = s.lowercase()
        if (arabic) {
            t = t.replace(harakat, "")
                .replace(Regex("[أإآٱ]"), "ا")
                .replace('ة', 'ه').replace('ى', 'ي')
                .replace('ؤ', 'و').replace('ئ', 'ي')
                .replace(Regex("[،؛؟!.,:\"'()\\-]"), " ")
        } else {
            t = t.replace('’', '\'')
            val map = mapOf(
                "i'm" to "i am", "it's" to "it is", "that's" to "that is", "what's" to "what is",
                "don't" to "do not", "doesn't" to "does not", "i'll" to "i will", "you're" to "you are",
                "can't" to "can not", "cannot" to "can not", "i'd" to "i would", "isn't" to "is not",
                "there's" to "there is", "let's" to "let us", "ok" to "okay"
            )
            t = t.replace(Regex("[^a-z0-9' ]"), " ")
            t = t.split(Regex("\\s+")).joinToString(" ") { map[it] ?: it }
            t = t.replace("'", "")
        }
        return t.split(Regex("\\s+")).filter { it.isNotBlank() }.joinToString(" ")
    }

    private fun levRatio(a: String, b: String): Double {
        if (a.isEmpty() && b.isEmpty()) return 1.0
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]; dp[0] = i
            for (j in 1..b.length) {
                val tmp = dp[j]
                dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
                prev = tmp
            }
        }
        return 1.0 - dp[b.length].toDouble() / maxOf(a.length, b.length)
    }

    private fun tokenDice(a: String, b: String): Double {
        val x = a.split(" ").filter { it.isNotEmpty() }
        val y = b.split(" ").filter { it.isNotEmpty() }.toMutableList()
        if (x.isEmpty() || y.isEmpty()) return 0.0
        var hit = 0
        for (w in x) { val k = y.indexOf(w); if (k >= 0) { hit++; y.removeAt(k) } }
        return 2.0 * hit / (x.size + b.split(" ").count { it.isNotEmpty() })
    }

    /** Kullanıcı cevabını değerlendirir: en iyi eşleşen örnek ve doğru mu. */
    fun check(input: String, turn: Turn, arabic: Boolean): Pair<Reply, Boolean> {
        val u = normalize(input, arabic)
        var best = turn.replies.first(); var bestScore = -1.0; var ok = false
        for (rep in turn.replies) {
            val n = normalize(rep.text, arabic)
            val score = maxOf(levRatio(u, n), tokenDice(u, n))
            val tokens = u.split(" ")
            val keysOk = rep.keys.isNotEmpty() && rep.keys.all { k ->
                val nk = normalize(k, arabic)
                if (nk.contains(" ")) (" $u ").contains(" $nk ")
                else tokens.any { it == nk || (arabic && it.startsWith(nk)) }
            }
            if (score > bestScore) { bestScore = score; best = rep }
            if (keysOk || score >= 0.6) { ok = true; if (score >= bestScore) best = rep }
        }
        return best to ok
    }
}
