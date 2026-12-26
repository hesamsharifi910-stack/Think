package com.hesamsharifi.think.data.tutorials

import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.domain.model.TutorialContent
import com.hesamsharifi.think.domain.model.TutorialExampleType

/**
 * Single source of truth for all 17 Persian game tutorials.
 * Both the first-time tutorial dialog and the Guide screens render directly from this repository.
 */
object GameTutorialRepository {
    private val tutorials: Map<GameId, TutorialContent> = mapOf(
        GameId.CUBE to TutorialContent(
            gameId = GameId.CUBE,
            titleFa = "مکعب",
            objectiveFa = "مکان خانه‌های قرمزی را که پس از یک وقفه کوتاه به رنگ آبی تغییر نمی‌کنند به خاطر بسپارید و شناسایی کنید.",
            stepsFa = listOf(
                "ابتدا صفحه‌ای ۷ در ۷ نمایش داده می‌شود و حدود ۳۵ درصد خانه‌ها به مدت ۵ ثانیه قرمز می‌شوند.",
                "سپس کل صفحه برای ۱ ثانیه به یک رنگ خنثی می‌رود تا جای خانه‌ها پنهان شود.",
                "بعد از آن همان خانه‌های قرمز دوباره آبی می‌شوند، به‌جز چند خانه هدف که خنثی باقی می‌مانند.",
                "برای دیدن راحت‌تر می‌توانید با دو انگشت بزرگ‌نمایی (زوم) کنید و صفحه را جابه‌جا کنید.",
                "ظرف ۱۵ ثانیه دقیقاً تمام خانه‌های هدف را لمس کنید."
            ),
            difficultyNoteFa = "آسان: ۲ خانه تغییرنیافته | متوسط: ۳ خانه | سخت: ۴ خانه",
            winConditionFa = "لمس درست تمام خانه‌های هدف پیش از پایان ۱۵ ثانیه.",
            endConditionFa = "با اولین لمس اشتباه یا تمام‌شدن زمان، بازی پایان می‌یابد و خانه‌های درست نشان داده می‌شوند.",
            inputNoteFa = "بزرگ‌نمایی دو انگشتی به‌عنوان لمس خانه ثبت نمی‌شود.",
            exampleCaptionFa = "خانه‌ای که قبلاً قرمز بوده و بعد آبی نشده، هدف درست است.",
            exampleType = TutorialExampleType.CUBE_GRID
        ),
        GameId.NUMBER_SEE to TutorialContent(
            gameId = GameId.NUMBER_SEE,
            titleFa = "عددبینی",
            objectiveFa = "اعداد ۱ تا ۲۰ را در یک جدول به‌هم‌ریخته با بیشترین سرعت و به ترتیب صعودی لمس کنید.",
            stepsFa = listOf(
                "یک جدول ۴ در ۵ شامل اعداد ۱ تا ۲۰ به‌صورت تصادفی نمایش داده می‌شود.",
                "از عدد ۱ شروع کنید و به‌ترتیب تا عدد ۲۰ پیش بروید.",
                "هر عدد درست سبز می‌شود و دیگر نیاز به لمس دوباره ندارد."
            ),
            winConditionFa = "لمس کامل اعداد ۱ تا ۲۰ پیش از پایان ۶۰ ثانیه.",
            endConditionFa = "با یک لمس اشتباه یا پایان زمان ۶۰ ثانیه‌ای، بازی فوراً پایان می‌یابد.",
            inputNoteFa = "رکورد بازی سریع‌ترین زمان پایان موفق است.",
            exampleCaptionFa = "بعد از ۱ باید ۲ و سپس ۳ را به همین ترتیب پیدا کنید.",
            exampleType = TutorialExampleType.NUMBER_SEE_GRID
        ),
        GameId.FOLLOW to TutorialContent(
            gameId = GameId.FOLLOW,
            titleFa = "دنبال‌کردن",
            objectiveFa = "با چشم، حرکت پیوسته نقطه قرمز روی اضلاع و قطرهای شکل هندسی را دنبال کنید.",
            stepsFa = listOf(
                "ابتدا سطح دشواری و یکی از سه شکل آن سطح را انتخاب کنید.",
                "پس از شمارش معکوس، نقطه قرمز با سرعت بسیار زیاد روی اضلاع و قطرهای داخلی شکل حرکت می‌کند.",
                "نیازی به لمس صفحه نیست؛ فقط با چشم نقطه را دنبال کنید.",
                "این بازی زمان‌دار نیست؛ هر زمان خواستید از دکمه توقف/ادامه یا خروج استفاده کنید."
            ),
            difficultyNoteFa = "آسان (مثلث، مربع، مستطیل · خیلی سریع) | متوسط (لوزی، پنج‌ضلعی، شش‌ضلعی · فوق‌سریع) | سخت (هفت‌ضلعی، هشت‌ضلعی، ده‌ضلعی · حداکثر سرعت)",
            winConditionFa = "تمرین آزاد و بدون محدودیت زمانی برای دنبال‌کردن چشمی نقطه قرمز.",
            endConditionFa = "این بازی تایمر، برد یا باخت ندارد؛ هر زمان مایل بودید خارج شوید.",
            inputNoteFa = "در حین اجرای فعال، صفحه نمایش روشن می‌ماند و با توقف آزاد می‌شود.",
            exampleCaptionFa = "نقطه قرمز ثابت و بدون درخشش فقط روی خطوط متصل و تقاطع‌های داخلی حرکت می‌کند.",
            exampleType = TutorialExampleType.FOLLOW_PATH
        ),
        GameId.COLOR_SEQUENCE to TutorialContent(
            gameId = GameId.COLOR_SEQUENCE,
            titleFa = "توالی رنگ‌ها",
            objectiveFa = "ترتیب روشن‌شدن و صدای چهار دکمه رنگی را به خاطر بسپارید و عیناً تکرار کنید.",
            stepsFa = listOf(
                "در هر مرحله یک توالی از رنگ‌ها همراه با آهنگ کوتاه اختصاصی پخش می‌شود.",
                "تا پایان پخش منتظر بمانید و سپس دقیقاً به همان ترتیب روی دکمه‌ها بزنید.",
                "بعد از هر تکرار موفق، یک رنگ تازه به انتهای توالی اضافه می‌شود."
            ),
            winConditionFa = "هرچه توالی طولانی‌تری را کامل و درست تکرار کنید رکوردتان بالاتر می‌رود.",
            endConditionFa = "اولین انتخاب اشتباه فوراً بازی را به پایان می‌رساند.",
            inputNoteFa = "در زمان پخش توالی، لمس دکمه‌ها نادیده گرفته می‌شود.",
            exampleCaptionFa = "ابتدا الگو پخش می‌شود، سپس همان ترتیب را از اول تکرار کنید.",
            exampleType = TutorialExampleType.COLOR_SEQUENCE_BARS
        ),
        GameId.PAIRS to TutorialContent(
            gameId = GameId.PAIRS,
            titleFa = "جفت‌ها",
            objectiveFa = "کارت‌های برگردانده‌شده را با کمک حافظه جفت کنید تا تمام صفحه باز شود.",
            stepsFa = listOf(
                "در هر نوبت دقیقاً دو کارت را انتخاب کنید تا تصویرشان دیده شود.",
                "اگر دو تصویر همسان باشند، باز و سبز می‌مانند.",
                "اگر همسان نباشند، پس از حدود ۰.۷ ثانیه دوباره برمی‌گردند."
            ),
            difficultyNoteFa = "آسان: ۱۲ کارت (۶ جفت) | متوسط: ۱۶ کارت (۸ جفت) | سخت: ۳۰ کارت (۱۵ جفت)",
            winConditionFa = "پیداکردن تمام جفت‌ها با کمترین حرکت و در سریع‌ترین زمان.",
            endConditionFa = "بازی وقتی تمام جفت‌ها پیدا شوند کامل می‌شود.",
            inputNoteFa = "بهترین زمان و کمترین حرکت هر سطح به‌طور جداگانه ذخیره می‌شوند.",
            exampleCaptionFa = "هر دو انتخاب، یک حرکت محاسبه می‌شود.",
            exampleType = TutorialExampleType.PAIRS_CARDS
        ),
        GameId.COLOR_OR_WORD to TutorialContent(
            gameId = GameId.COLOR_OR_WORD,
            titleFa = "رنگ یا کلمه؟",
            objectiveFa = "رنگ واقعی حروف نوشته را انتخاب کنید، نه معنی کلمه‌ای که خوانده می‌شود.",
            stepsFa = listOf(
                "در هر مرحله نام یک رنگ، رنگ حروف و حتی ترتیب دکمه‌های پاسخ کاملاً تصادفی انتخاب می‌شوند (تکرار نیز مجاز است).",
                "فقط به رنگ نوشته‌شدن حروف دقت کنید و دکمه همان رنگ را بزنید.",
                "فرصت شما ۴۵ ثانیه است و پاسخ درست ۱+ و پاسخ غلط ۱− امتیاز دارد."
            ),
            winConditionFa = "کسب بیشترین امتیاز خالص تا پایان ۴۵ ثانیه.",
            endConditionFa = "با رسیدن تایمر به صفر، نتیجه نمایش داده می‌شود.",
            exampleCaptionFa = "اگر واژه «قرمز» با رنگ آبی نوشته شده باشد، پاسخ درست «آبی» است.",
            exampleType = TutorialExampleType.COLOR_OR_WORD_SAMPLE
        ),
        GameId.NUMBER_MEMORY to TutorialContent(
            gameId = GameId.NUMBER_MEMORY,
            titleFa = "حافظه اعداد",
            objectiveFa = "عدد نمایش‌داده‌شده را حفظ کنید و پس از پنهان‌شدن دقیقاً وارد نمایید.",
            stepsFa = listOf(
                "بازی با یک عدد ۳ رقمی (بدون صفر در ابتدا) شروع می‌شود.",
                "عدد تنها برای مدت کوتاهی دیده می‌شود و سپس پنهان می‌گردد.",
                "با صفحه‌کلید عددی فارسی پاسخ را وارد و دکمه تأیید را بزنید.",
                "پس از هر پاسخ درست، یک رقم به طول عدد اضافه می‌شود."
            ),
            difficultyNoteFa = "آسان: نمایش ۳ ثانیه (عادی) | متوسط: ۲ ثانیه (عادی) | سخت: ۱.۵ ثانیه (ورود معکوس!)",
            winConditionFa = "رسیدن به بلندترین تعداد رقم با پاسخ درست.",
            endConditionFa = "اولین پاسخ اشتباه بازی را پایان می‌دهد و پاسخ درست را نمایش می‌دهد.",
            exampleCaptionFa = "در حالت سخت، اگر عدد ۴۷۲ نمایش داده شد باید ۲۷۴ وارد کنید.",
            exampleType = TutorialExampleType.NUMBER_MEMORY_SAMPLE
        ),
        GameId.WHATS_CHANGED to TutorialContent(
            gameId = GameId.WHATS_CHANGED,
            titleFa = "چه چیز عوض شد؟",
            objectiveFa = "در میان شکل‌های جدول، تنها شکلی را که پس از یک لحظه کوتاه تغییر کرده بیابید.",
            stepsFa = listOf(
                "تعدادی شکل رنگی با جهت‌های مختلف روی جدول ۴ در ۴ نمایش داده می‌شوند.",
                "پس از زمان مشخص، صفحه به مدت نیم ثانیه خالی می‌شود.",
                "در چیدمان جدید دقیقاً یک شکل از نظر رنگ، نوع یا زاویه تغییر کرده است.",
                "روی خانه آن شکل تغییرکرده بزنید."
            ),
            difficultyNoteFa = "آسان: ۴ شکل (۴ ثانیه) | متوسط: ۷ شکل (۳ ثانیه) | سخت: ۱۰ شکل (۲ ثانیه)",
            winConditionFa = "بیشترین پاسخ درست از مجموع ۱۰ پرسش.",
            endConditionFa = "پس از پرسش دهم نتیجه نمایش داده می‌شود.",
            exampleCaptionFa = "در هر پرسش فقط یک ویژگی از یک شکل عوض می‌شود.",
            exampleType = TutorialExampleType.WHATS_CHANGED_COMPARE
        ),
        GameId.WHERE_ARE_OBJECTS to TutorialContent(
            gameId = GameId.WHERE_ARE_OBJECTS,
            titleFa = "اشیا کجایند؟",
            objectiveFa = "جای دقیق اشیای نمایش‌داده‌شده در جدول را حفظ کنید و به پرسش‌ها پاسخ دهید.",
            stepsFa = listOf(
                "تعدادی آیکون متمایز در خانه‌های مختلف جدول ۴ در ۴ قرار می‌گیرند.",
                "پس از تمام‌شدن زمان مشاهده، همه شکل‌ها پنهان می‌شوند.",
                "در هر نوبت نام یکی از همان اشیا پرسیده می‌شود و باید خانه‌اش را لمس کنید."
            ),
            difficultyNoteFa = "آسان: ۴ شیء (۵ ثانیه) | متوسط: ۶ شیء (۴ ثانیه) | سخت: ۸ شیء (۳ ثانیه)",
            winConditionFa = "پیداکردن درست مکان بیشترین تعداد از اشیای پرسیده‌شده.",
            endConditionFa = "فقط اشیایی که نمایش داده شده‌اند پرسیده می‌شوند و هرکدام دقیقاً یک بار.",
            exampleCaptionFa = "مثلاً اگر بپرسد «کلید کجا بود؟»، خانه قبلی کلید را بزنید.",
            exampleType = TutorialExampleType.WHERE_OBJECTS_GRID
        ),
        GameId.HIDDEN_PATH to TutorialContent(
            gameId = GameId.HIDDEN_PATH,
            titleFa = "مسیر پنهان",
            objectiveFa = "مسیر خانه‌هایی را که به ترتیب روشن می‌شوند به خاطر بسپارید و دقیقاً تکرار کنید.",
            stepsFa = listOf(
                "در هر دور، یک مسیر متصل (فقط بالا، پایین، چپ یا راست) خانه به خانه روشن می‌شود.",
                "پس از پایان نمایش، خانه‌ها خاموش می‌شوند.",
                "باید همان خانه‌ها را با همان ترتیب اولیه لمس کنید؛ هر خانه درست فقط لحظه‌ای چشمک می‌زند و به حالت عادی برمی‌گردد تا جای لمس‌های قبلی دیده نشود."
            ),
            difficultyNoteFa = "آسان: جدول ۴×۴ (شروع ۴ خانه) | متوسط: ۵×۵ (شروع ۵) | سخت: ۶×۶ (شروع ۶)",
            winConditionFa = "هر دور موفق طول مسیر را یک خانه افزایش می‌دهد تا پرشدن کل جدول.",
            endConditionFa = "اولین لمس اشتباه بازی را پایان می‌دهد.",
            exampleCaptionFa = "مسیر هرگز حرکت مورب ندارد و همه خانه‌ها همسایه عمودی یا افقی‌اند.",
            exampleType = TutorialExampleType.HIDDEN_PATH_GRID
        ),
        GameId.BALL_AND_CUPS to TutorialContent(
            gameId = GameId.BALL_AND_CUPS,
            titleFa = "توپ و لیوان",
            objectiveFa = "پس از جابه‌جایی سریع لیوان‌ها، لیوان حاوی توپ را دقیق انتخاب کنید.",
            stepsFa = listOf(
                "در ابتدای هر دور، توپ زیر یکی از لیوان‌ها نشان داده و سپس پنهان می‌شود.",
                "لیوان‌ها به‌صورت روان با یکدیگر جابه‌جا می‌شوند؛ چشمتان را از لیوان هدف برندارید.",
                "پس از پایان حرکت‌ها، لیوان درست را لمس کنید."
            ),
            difficultyNoteFa = "آسان: ۳ لیوان (۵ جابه‌جایی، آرام) | متوسط: ۴ لیوان (۸، متوسط) | سخت: ۵ لیوان (۱۲، سریع)",
            winConditionFa = "هر پاسخ درست ۲ جابه‌جایی به دور بعدی اضافه می‌کند.",
            endConditionFa = "اولین انتخاب اشتباه دور متوالی را پایان می‌دهد.",
            inputNoteFa = "در هنگام حرکت لیوان‌ها امکان انتخاب غیرفعال است.",
            exampleCaptionFa = "هویت لیوان حامل توپ در طول تمام انیمیشن‌ها حفظ می‌شود.",
            exampleType = TutorialExampleType.BALL_AND_CUPS_ROW
        ),
        GameId.MIDDLE_ARROW to TutorialContent(
            gameId = GameId.MIDDLE_ARROW,
            titleFa = "فلش میانی",
            objectiveFa = "بدون توجه به فلش‌های کناری، فقط جهت فلش دقیقاً وسط ردیف را انتخاب کنید.",
            stepsFa = listOf(
                "در هر سؤال پنج فلش در یک ردیف نمایش داده می‌شود.",
                "فلش‌های اطراف برای انحراف توجه هستند و فقط فلش سوم (میانی) مهم است.",
                "با دکمه‌های جهت‌دار پایین پاسخ دهید؛ درست ۱+ و غلط ۱− امتیاز دارد."
            ),
            winConditionFa = "کسب بیشترین امتیاز خالص در ۴۵ ثانیه.",
            endConditionFa = "با اتمام زمان ۴۵ ثانیه‌ای نتیجه ثبت می‌شود.",
            exampleCaptionFa = "فقط به فلش علامت‌خورده در مرکز ردیف توجه کنید.",
            exampleType = TutorialExampleType.MIDDLE_ARROW_ROW
        ),
        GameId.FIND_DIFFERENT to TutorialContent(
            gameId = GameId.FIND_DIFFERENT,
            titleFa = "تفاوت را بیاب",
            objectiveFa = "در جدول ۴ در ۴، تنها شکلی را که از نظر رنگ یا چرخش متفاوت است لمس کنید.",
            stepsFa = listOf(
                "در هر مرحله ۱۶ شکل نمایش داده می‌شود که دقیقاً یکی از آن‌ها تفاوت دارد.",
                "با هر پاسخ درست، ۱ امتیاز می‌گیرید و تفاوت در سؤال بعدی ظریف‌تر می‌شود.",
                "پاسخ اشتباه بازی را قطع نمی‌کند و فقط یک اعلان کوتاه نشان می‌دهد."
            ),
            winConditionFa = "پیداکردن بیشترین تعداد شکل متفاوت در ۶۰ ثانیه.",
            endConditionFa = "پایان زمان ۶۰ ثانیه‌ای دور را به اتمام می‌رساند.",
            exampleCaptionFa = "تفاوت می‌تواند اختلاف ملایم رنگ یا زاویه باشد.",
            exampleType = TutorialExampleType.FIND_DIFFERENT_GRID
        ),
        GameId.QUICK_MATH to TutorialContent(
            gameId = GameId.QUICK_MATH,
            titleFa = "ریاضی سریع",
            objectiveFa = "سؤال‌های جمع، تفریق و ضرب را با سرعت و دقت از میان چهار گزینه حل کنید.",
            stepsFa = listOf(
                "مدت بازی ۶۰ ثانیه است و پاسخ‌های تفریق هرگز منفی نیستند.",
                "دقیقاً یک گزینه درست و سه گزینه انحرافی متفاوت نمایش داده می‌شود.",
                "پاسخ درست ۱+ و پاسخ اشتباه ۱− امتیاز دارد."
            ),
            difficultyNoteFa = "آسان: اعداد ۱ تا ۱۰ | متوسط: ۱ تا ۵۰ | سخت: ۱ تا ۱۰۰",
            winConditionFa = "بالاترین امتیاز خالص تا پایان ۶۰ ثانیه.",
            endConditionFa = "با صفرشدن تایمر نتیجه نمایش داده می‌شود.",
            exampleCaptionFa = "چهار گزینه همیشه بدون تکرار تولید می‌شوند.",
            exampleType = TutorialExampleType.QUICK_MATH_SAMPLE
        ),
        GameId.NEXT_NUMBER to TutorialContent(
            gameId = GameId.NEXT_NUMBER,
            titleFa = "عدد بعدی",
            objectiveFa = "رابطه میان اعداد دنباله را کشف کنید و گزینه ادامه درست را انتخاب نمایید.",
            stepsFa = listOf(
                "این بازی شامل ۱۰ سؤال با چهار گزینه متمایز است.",
                "سؤال‌ها از خانواده‌های الگویی تعریف‌شده برنامه ساخته می‌شوند: حسابی، هندسی صحیح، مربع‌ها، مثلثی، فیبوناچی‌گونه و اختلاف متناوب.",
                "در هر سؤال تنها یک گزینه با الگوی مولد مطابقت دارد."
            ),
            winConditionFa = "کسب بیشترین پاسخ درست از ۱۰ سؤال.",
            endConditionFa = "پاسخ اشتباه امتیاز منفی ندارد و پس از ۱۰ سؤال نتیجه اعلام می‌شود.",
            inputNoteFa = "توجه: هر دنباله بر اساس خانواده‌های الگویی استاندارد همین بازی تولید می‌شود.",
            exampleCaptionFa = "مثلاً در ۲، ۴، ۶، ۸ عدد بعدی ۱۰ است (اختلاف ثابت +۲).",
            exampleType = TutorialExampleType.NEXT_NUMBER_SAMPLE
        ),
        GameId.WORD_MEMORY to TutorialContent(
            gameId = GameId.WORD_MEMORY,
            titleFa = "حافظه واژگان",
            objectiveFa = "واژه‌های نمایش‌داده‌شده را حفظ کنید و از میان فهرست بزرگ‌تر دوباره انتخاب کنید.",
            stepsFa = listOf(
                "تعدادی واژه فارسی برای چند ثانیه نمایش داده می‌شوند.",
                "سپس فهرستی دو برابر بزرگ‌تر شامل همه واژه‌های قبلی و واژه‌های تازه نشان داده می‌شود.",
                "واژه‌های قبلی را انتخاب کنید و در پایان دکمه تأیید را بزنید."
            ),
            difficultyNoteFa = "آسان: ۶ واژه از ۱۲ (۴ ثانیه) | متوسط: ۹ از ۱۸ (۵ ثانیه) | سخت: ۱۲ از ۲۴ (۶ ثانیه)",
            winConditionFa = "انتخاب درست بیشترین تعداد از واژه‌های اصلی.",
            endConditionFa = "انتخاب واژه‌های انحرافی امتیازی ندارد و پس از تأیید نتیجه محاسبه می‌شود.",
            exampleCaptionFa = "با ضربه دوباره روی هر واژه می‌توانید آن را از انتخاب خارج کنید.",
            exampleType = TutorialExampleType.WORD_MEMORY_CHIPS
        ),
        GameId.SCRAMBLED_WORD to TutorialContent(
            gameId = GameId.SCRAMBLED_WORD,
            titleFa = "واژه به‌هم‌ریخته",
            objectiveFa = "با مرتب‌کردن کاشی‌های حروف فارسی، یک واژه معتبر بسازید.",
            stepsFa = listOf(
                "در هر معما، حروف یک واژه فارسی به‌هم ریخته و به شکل کاشی نمایش داده می‌شوند.",
                "روی کاشی‌ها بزنید تا در ردیف پاسخ چیده شوند (یا برای بازگشت دوباره لمسشان کنید).",
                "تمام واژه‌های معتبر فرهنگ لغت برنامه که دقیقاً از همین حروف ساخته شوند پذیرفته می‌شوند!"
            ),
            winConditionFa = "حل حداکثر ۱۰ معما در سقف ۱۲۰ ثانیه.",
            endConditionFa = "پاسخ غلط اجازه تلاش دوباره می‌دهد و با پایان ۱۲۰ ثانیه تعداد حل‌شده‌ها ثبت می‌شود.",
            inputNoteFa = "نیازی به صفحه‌کلید گوشی نیست؛ همه چیز با کاشی‌های لمسی انجام می‌شود.",
            exampleCaptionFa = "حروف «ت ـ ا ـ ک ـ ب» می‌تواند واژه «کتاب» را بسازد.",
            exampleType = TutorialExampleType.SCRAMBLED_WORD_TILES
        )
    )

    fun tutorialFor(gameId: GameId): TutorialContent =
        tutorials[gameId] ?: error("Missing tutorial for $gameId")

    fun allTutorials(): List<TutorialContent> =
        GameId.entries.map { tutorialFor(it) }
}
