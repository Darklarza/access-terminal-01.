ACCESS TERMINAL 01 — Android 2.3.7 (API 10)

ІНСТРУКЦІЯ БЕЗ ВСТАНОВЛЕННЯ ANDROID STUDIO
1. Відкрий github.com, увійди у свій акаунт.
2. Створи новий репозиторій (New repository), наприклад access-terminal-01.
3. Розпакуй ЦЕЙ ZIP на комп'ютері.
4. Завантаж ВМІСТ папки AccessTerminal01_GitHub у корінь репозиторію.
   Важливо: папка .github прихована у деяких файлових менеджерах.
   На GitHub у вкладці Code має бути AndroidManifest.xml, scripts/,
   src/ та .github/workflows/build-apk.yml.
5. У вкладці Actions обери Build Android 2.3 APK -> Run workflow -> Run workflow.
   Збирання також стартує автоматично після завантаження в гілку main.
6. Відкрий успішний запуск Actions, знизу знайди Artifacts,
   завантаж AccessTerminal01-Android-2.3-APK та розпакуй його.
7. Скопіюй AccessTerminal01.apk на PocketBook A7 та встанови.

Увага: APK збирається у хмарі, не перевірений на справжньому PocketBook.
Мінімальна версія Android — API 10. Компіляція використовує Android SDK API 28,
але не змінює minSdkVersion 10. Підпис — тестовий (новий на кожному запуску),
тому перед перевстановленням іншої збірки може знадобитися видалити попередню.
Спочатку збережи свої TXT-файли окремо.

Функції: NEW / OPEN / SAVE, AUTOSAVE.TXT, зелений/бурштиновий кольори,
лічильник символів/слів, Ctrl+S/O/N, сенсорні кнопки, UTF-8.
Файли: зовнішня пам'ять /AccessTerminal01/*.txt.
Scanlines ще немає: спочатку перевіримо базову роботу.
