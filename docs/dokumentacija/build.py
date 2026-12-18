import html, os
LOGO = open(os.path.join(os.path.dirname(__file__), 'logo.svg.txt')).read()
def logo(size): return LOGO % (size, size)
def code(s): return '<pre><code>' + html.escape(s.strip('\n')) + '</code></pre>'
def shot(name, cap): return f'<figure><img src="../screenshots/{name}.png"><figcaption>{cap}</figcaption></figure>'

body = []
A = body.append

# ---------------- Naslovna
A(f'''
<section class="cover">
  <div class="cover-logo">{logo(170)}</div>
  <h1 class="title">Five<span>Star</span></h1>
  <p class="subtitle">Android aplikacija za fitnes, personalne trenere,<br>planove treninga i ishrane</p>
  <div class="cover-meta">
    <p><b>Autor:</b> Vladica Rizić</p>
    <p><b>Predmet:</b> Mobilno računarstvo</p>
    <p><b>Tehnologije:</b> Kotlin · Jetpack Compose · Firebase (Auth, Cloud Firestore, Storage)</p>
    <p><b>Datum:</b> decembar 2026.</p>
  </div>
  <p class="cover-note">Projektna dokumentacija – opis zahteva, arhitekture, baze podataka, ključnih delova koda,
  testiranja i odgovori na moguća pitanja na odbrani.</p>
</section>
''')

# ---------------- Sadržaj
toc = [
 ("1", "Uvod i ideja aplikacije"), ("2", "Zahtevi iz plana i kako su ispunjeni"), ("3", "Korišćene tehnologije"),
 ("4", "Arhitektura aplikacije"), ("5", "Struktura projekta"), ("6", "Baza podataka (Cloud Firestore)"),
 ("7", "Bezbednost – Firestore pravila"), ("8", "Uloge i tokovi korišćenja"), ("9", "Ključni delovi koda"),
 ("10", "Dizajn i korisnički interfejs"), ("11", "Testiranje"), ("12", "Pokretanje projekta"),
 ("13", "Ograničenja i dalji razvoj"), ("14", "Pitanja za odbranu i odgovori"),
]
A('<section class="page"><h2 class="noline">Sadržaj</h2><ol class="toc">' + ''.join(f'<li><span>{n}.</span> {t}</li>' for n,t in toc) + '</ol></section>')

# ---------------- 1
A('''
<section class="page">
<h2>1. Uvod i ideja aplikacije</h2>
<p><b>FiveStar</b> je Android aplikacija koja povezuje korisnike koji žele da vežbaju i hrane se zdravije sa
<b>personalnim trenerima</b>. Korisnik se registruje, unese osnovne podatke (težinu, visinu, godine, pol i cilj),
izabere paket pretplate i – ako izabere PRO ili PREMIUM – njegov zahtev stiže svim trenerima. <b>Prvi trener koji
prihvati</b> postaje njegov personalni trener i šalje mu planove treninga i ishrane.</p>
<p>Aplikacija ima tri uloge:</p>
<ul>
<li><b>Klijent</b> – prati dnevne aktivnosti (koraci, voda, trening, obroci, težina), dobija planove i video od trenera, dopisuje se sa trenerom i ocenjuje ga.</li>
<li><b>Personalni trener</b> – prihvata klijente, pravi nedeljne i dnevne planove, snima/šalje video, koristi kalkulator kalorija i prati napredak klijenata.</li>
<li><b>Administrator</b> – odobrava trenere, menja uloge i blokira naloge.</li>
</ul>
<p>Aplikacija se može koristiti <b>samo uz registraciju i prijavu</b>. Svi podaci se čuvaju u bazi
<b>Cloud Firestore</b> i osvežavaju se <b>u realnom vremenu</b> – na primer, kada trener pošalje plan,
klijent ga odmah vidi bez osvežavanja ekrana.</p>
<h3>Paketi pretplate</h3>
<table>
<tr><th>Funkcija</th><th>FREE</th><th>PRO</th><th>PREMIUM</th></tr>
<tr><td>Registracija, pop-up sa težinom, visinom i ciljem</td><td>✔</td><td>✔</td><td>✔</td></tr>
<tr><td>Početna: koraci (senzor telefona), voda, napredak, podsetnici</td><td>✔</td><td>✔</td><td>✔</td></tr>
<tr><td>Grafikon težine sa trendom (linearna regresija)</td><td>✔</td><td>✔</td><td>✔</td></tr>
<tr><td>Personalni trener (prvi koji prihvati zahtev)</td><td></td><td>✔</td><td>✔</td></tr>
<tr><td>Čet sa trenerom i ocena trenera (1–5 zvezdica)</td><td></td><td>✔</td><td>✔</td></tr>
<tr><td>Plan treninga i plan ishrane za sledeću nedelju</td><td></td><td>✔</td><td>✔</td></tr>
<tr><td>Nedeljno praćenje aktivnosti (grafikon)</td><td></td><td>✔</td><td>✔</td></tr>
<tr><td>Video trening od trenera za današnji dan</td><td></td><td></td><td>✔</td></tr>
<tr><td>Obroci za dan koje trener izračuna kalkulatorom kalorija</td><td></td><td></td><td>✔</td></tr>
<tr><td>Svakodnevno praćenje (heatmapa, niz uzastopnih dana, rekordi)</td><td></td><td></td><td>✔</td></tr>
</table>
<p class="note">Cene (simulirano plaćanje): PRO 1.990 RSD, PREMIUM 3.990 RSD mesečno. PREMIUM uključuje sve iz PRO paketa.</p>
</section>
''')

# ---------------- 2
A('''
<section class="page">
<h2>2. Zahtevi iz plana i kako su ispunjeni</h2>
<table class="req">
<tr><th>Zahtev iz plana aplikacije</th><th>Rešenje u aplikaciji</th></tr>
<tr><td>Kotlin, Android Studio, Jetpack Compose</td><td>Ceo UI je napisan u Compose-u (Material 3), bez XML layout-a. Kotlin 2.1, minSdk 26 (Android 8), targetSdk 35.</td></tr>
<tr><td>Baza: Firebase</td><td>Firebase Authentication (email/lozinka), Cloud Firestore (svi podaci), Firebase Storage (video).</td></tr>
<tr><td>Korisnici, admin, personalni treneri sa pristupom klijentima</td><td>Polje <code>role</code> (CLIENT / TRAINER / ADMIN). Trener vidi samo svoje klijente – to proveravaju Firestore pravila (<code>isMyClient</code>).</td></tr>
<tr><td>Planovi vežbanja i ishrane</td><td>Kolekcije <code>workoutPlans</code> i <code>mealPlans</code>; nedeljni (WEEKLY) i dnevni (DAILY) planovi.</td></tr>
<tr><td>Korišćenje samo uz registraciju / prijavu</td><td><code>SessionViewModel</code> prati stanje prijave; neprijavljen korisnik vidi samo ekrane za prijavu/registraciju.</td></tr>
<tr><td>Pop-up posle prijave: težina, visina, cilj (mršavljenje, mišići, kilogrami, zdrav život, drugo)</td><td><code>OnboardingDialog</code> u 3 koraka (mere + godine + pol → cilj, uz slobodan unos za „Drugo“ → paket). Ne može se zatvoriti dok se ne popuni.</td></tr>
<tr><td>Uz pretplatu podaci idu trenerima, prvi koji prihvati preuzima klijenta</td><td>Kolekcija <code>clientRequests</code>; prihvatanje radi <b>Firestore transakcija</b> – i kad dva trenera kliknu istovremeno, klijenta dobija samo prvi.</td></tr>
<tr><td>Početna: dnevne aktivnosti, podsetnici, koraci, podsetnik za trening i obroke</td><td>Prsten napretka, koraci sa senzora telefona, flaša vode, lista današnjih obaveza (trening u zadato vreme, obroci) i jutarnje obaveštenje u 8h (WorkManager).</td></tr>
<tr><td>PRO: trening i ishrana za sledeću nedelju, praćenje aktivnosti nedeljno</td><td>Trener pravi plan za tekuću ili sledeću nedelju; klijent ima nedeljni grafikon aktivnosti.</td></tr>
<tr><td>PREMIUM: trener snima video za današnji trening (kao Instagram primer)</td><td>Trener otprema video iz galerije (Storage) ili nalepi link (Instagram/YouTube); klijent ga pušta u ugrađenom plejeru (Media3 ExoPlayer).</td></tr>
<tr><td>PREMIUM: trener izračuna i preporuči obroke za dan</td><td>Kalkulator kalorija (Mifflin-St Jeor) + automatski predlog obroka iz biblioteke; trener može da izmeni svaki obrok.</td></tr>
<tr><td>PREMIUM: praćenje aktivnosti svakodnevno</td><td>Heatmapa poslednjih nedelja, niz uzastopnih aktivnih dana, rekordi i dnevni zapisi.</td></tr>
<tr><td>Dizajn po priloženim slikama i paleti boja</td><td>Paleta #151C08, #4C621A, #A4C639, #D8EB8A, #F5F9DC; „glass“ kartice, fotografije kao pozadine, figura tela za izbor mišićnih grupa.</td></tr>
</table>
<h3>Dodato van osnovnog plana</h3>
<ul>
<li><b>Čet</b> klijent ↔ trener u realnom vremenu, sa oznakom nepročitanih poruka.</li>
<li><b>Grafikon težine</b> sa trendom (kg nedeljno) izračunatim linearnom regresijom.</li>
<li><b>Ocena trenera</b> (1–5 zvezdica + komentar), prosek i raspodela ocena – uklapa se u ime „FiveStar“.</li>
<li><b>Admin panel</b> i odobravanje trenera (niko ne može sam sebe da proglasi trenerom ili adminom).</li>
<li><b>Logo, splash ekran i animacija</b> – teg i pet zvezdica koje se pale jedna po jedna.</li>
<li><b>Demo režim</b> – cela aplikacija radi sa izmišljenim podacima, bez interneta (za prezentaciju).</li>
</ul>
</section>
''')

# ---------------- 3
A('''
<section class="page">
<h2>3. Korišćene tehnologije</h2>
<table>
<tr><th>Tehnologija</th><th>Verzija</th><th>Za šta se koristi</th></tr>
<tr><td>Kotlin</td><td>2.1.21</td><td>Programski jezik cele aplikacije; korutine i Flow za asinhroni rad.</td></tr>
<tr><td>Jetpack Compose + Material 3</td><td>BOM 2025.05</td><td>Deklarativni UI – ekran je funkcija stanja.</td></tr>
<tr><td>Navigation Compose</td><td>2.9.0</td><td>Navigacija između ekrana (posebni grafovi za klijenta, trenera i admina).</td></tr>
<tr><td>Lifecycle ViewModel</td><td>2.9.0</td><td>ViewModel-i preživljavaju rotaciju ekrana; <code>StateFlow</code> za stanje.</td></tr>
<tr><td>Firebase Authentication</td><td>BOM 33.14</td><td>Registracija i prijava emailom i lozinkom, reset lozinke.</td></tr>
<tr><td>Cloud Firestore</td><td>BOM 33.14</td><td>NoSQL baza; snapshot listeneri za podatke u realnom vremenu; transakcije i batch upisi.</td></tr>
<tr><td>Firebase Storage</td><td>BOM 33.14</td><td>Otpremanje video snimaka trenera.</td></tr>
<tr><td>Media3 ExoPlayer</td><td>1.6.1</td><td>Puštanje videa u aplikaciji.</td></tr>
<tr><td>WorkManager</td><td>2.10.1</td><td>Svakodnevno jutarnje obaveštenje (radi i kada je aplikacija zatvorena).</td></tr>
<tr><td>SensorManager (TYPE_STEP_COUNTER)</td><td>Android API</td><td>Brojanje koraka hardverskim senzorom telefona.</td></tr>
<tr><td>Core SplashScreen</td><td>1.0.1</td><td>Sistemski splash ekran, isti na Androidu 8–15.</td></tr>
<tr><td>Coil</td><td>2.7.0</td><td>Učitavanje slika.</td></tr>
<tr><td>JUnit 4 + Paparazzi</td><td>4.13 / 2.0</td><td>Unit testovi logike i „snimci ekrana“ Compose komponenti bez emulatora.</td></tr>
</table>
<h3>Zašto Firebase?</h3>
<p>Firebase ne zahteva sopstveni server: autentifikacija, baza i skladište fajlova su gotove usluge. Firestore
podržava <b>real-time</b> osluškivanje promena, <b>offline keš</b> (aplikacija radi i kad mreža nakratko nestane) i
<b>pravila bezbednosti</b> koja se izvršavaju na serveru, pa klijent ne može da zaobiđe proveru menjanjem aplikacije.</p>
<h3>Zašto Jetpack Compose?</h3>
<p>Compose je moderan, preporučeni način pravljenja UI-a na Androidu. Ekran se opisuje kao funkcija stanja
(<code>UI = f(stanje)</code>): kada se stanje promeni (npr. stigne nova poruka iz baze), Compose sam ponovo iscrta
samo delove koji su se promenili. Manje koda nego sa XML layout-ima i lakše pravljenje animacija i grafikona.</p>
</section>
''')

# ---------------- 4 Arhitektura
A('''
<section class="page">
<h2>4. Arhitektura aplikacije</h2>
<p>Aplikacija koristi arhitekturu <b>MVVM</b> (Model – View – ViewModel) uz <b>Repository</b> obrazac i
jednostavan ručni <b>Dependency Injection</b> (<code>AppContainer</code>).</p>
<div class="diagram">
  <div class="box ui">Compose ekrani (View)<small>HomeScreen, WorkoutsScreen, ChatScreen…</small></div>
  <div class="arrow">↓ događaji (klik) &nbsp;&nbsp; ↑ stanje (StateFlow)</div>
  <div class="box vm">ViewModel<small>ClientViewModel, TrainerViewModel, RatingViewModel…</small></div>
  <div class="arrow">↓ pozivi (suspend fun) &nbsp;&nbsp; ↑ podaci (Flow)</div>
  <div class="box repo">Repository interfejsi<small>UserRepository, PlanRepository, ChatRepository, RatingRepository…</small></div>
  <div class="split">
    <div class="box fb">Firebase implementacija<small>FirebaseUserRepository… → Auth, Firestore, Storage</small></div>
    <div class="box demo">Demo implementacija<small>DemoUserRepository… → DemoStore (memorija)</small></div>
  </div>
</div>
<h3>Uloga svakog sloja</h3>
<ul>
<li><b>View (Compose)</b> – samo prikazuje stanje i javlja šta je korisnik uradio. Nema poslovne logike niti poziva baze.</li>
<li><b>ViewModel</b> – drži stanje ekrana kao <code>StateFlow</code>, poziva repozitorijume, pretvara greške u poruke na srpskom.
Preživljava rotaciju ekrana.</li>
<li><b>Repository</b> – jedino mesto koje zna odakle dolaze podaci. ViewModel zna samo za <b>interfejs</b>
(<code>data/repository/Repositories.kt</code>), ne i za Firebase.</li>
<li><b>AppContainer</b> – pravi sve repozitorijume na jednom mestu. Postoje dve verzije:
<code>FirebaseContainer</code> (prava baza) i <code>DemoContainer</code> (izmišljeni podaci u memoriji).</li>
</ul>
<h3>Tok podataka u realnom vremenu</h3>
<p>Firestore <i>snapshot listener</i> se pretvara u Kotlin <code>Flow</code> pomoću <code>callbackFlow</code>.
ViewModel ga pretvara u <code>StateFlow</code> (<code>stateIn</code>), a ekran ga čita sa
<code>collectAsStateWithLifecycle()</code>. Kada se dokument u bazi promeni, nova vrednost prolazi kroz ceo lanac
i Compose ponovo iscrta ekran. Kada ekran nije vidljiv, osluškivanje se automatski gasi
(<code>SharingStarted.WhileSubscribed(5000)</code>) – štedi bateriju i broj čitanja iz baze.</p>
<p class="note"><b>Prednost Repository obrasca u praksi:</b> zahvaljujući interfejsima, demo režim je dodat bez ijedne
izmene u ViewModel-ima i ekranima – samo je napisana druga implementacija istih interfejsa.</p>
<h3>Navigacija prema ulozi</h3>
<p><code>FiveStarRoot</code> (fajl <code>ui/navigation/Root.kt</code>) posmatra prijavljenog korisnika i bira ceo deo aplikacije:</p>
''' + code('''
when {
    user.blocked -> InfoScreen("Nalog je blokiran", ...)
    user.roleEnum == UserRole.ADMIN -> AdminShell(user, onLogout = session::logout)
    user.roleEnum == UserRole.TRAINER && !user.trainerApproved -> InfoScreen("Zahtev je poslat ⏳", ...)
    user.roleEnum == UserRole.TRAINER -> TrainerShell(user, onLogout = session::logout)
    else -> ClientShell(user, onLogout = session::logout)
}''') + '''
<p>Pošto je i korisnički dokument Flow, kada admin promeni ulogu u bazi, aplikacija se <b>odmah</b> prebaci na drugi deo, bez ponovne prijave.</p>
</section>
''')

# ---------------- 5 Struktura
A('''
<section class="page">
<h2>5. Struktura projekta</h2>
''' + code('''
app/src/main/java/com/fivestar/app/
├── FiveStarApp.kt          Application: izbor izvora podataka (Firebase / demo), kanal obaveštenja
├── MainActivity.kt         SplashScreen API, uvodna animacija, FiveStarRoot
├── AppContainer.kt         interfejs + FirebaseContainer (ručni Dependency Injection)
├── data/
│   ├── model/              User, ClientRequest, WorkoutPlan, MealPlan, DailyActivity, Chat, Rating, enumi,
│   │                       biblioteka vežbi i obroka
│   ├── repository/         Repositories.kt – interfejsi repozitorijuma
│   │   └── firebase/       implementacije nad Firebase Auth / Firestore / Storage
│   └── demo/               DemoStore (baza u memoriji), demo repozitorijumi, DemoContainer
├── util/                   NutritionCalculator, WeightStats, StepCounter, Reminders (WorkManager), DateUtils
└── ui/
    ├── theme/              boje, tipografija
    ├── components/         glass kartice, dugmad, grafikoni, figura tela, grafikon težine, logo, splash
    ├── common/             pomoćne funkcije za ViewModel, prevod grešaka
    ├── navigation/         Root – izbor dela aplikacije prema ulozi
    ├── auth/               dobrodošlica, prijava, registracija, izbor demo uloge
    ├── onboarding/         pop-up: mere, cilj, paket
    ├── client/             početna, trening, ishrana, aktivnost, profil, pretplata, video
    ├── trainer/            zahtevi, klijenti, detalji klijenta, editor treninga, editor ishrane
    ├── admin/              admin panel
    ├── chat/               čet
    └── rating/             ocene trenera
firebase/                   firestore.rules, storage.rules
app/src/test/               unit testovi i Paparazzi testovi ekrana
docs/                       plan aplikacije, referentne slike dizajna, snimci ekrana, ova dokumentacija''') + '''
<p>Ukupno oko <b>60 Kotlin fajlova</b> i <b>~7.100 linija koda</b> aplikacije, plus <b>~470 linija testova</b>.</p>
<h3>Glavni ekrani po ulozi</h3>
<table>
<tr><th>Uloga</th><th>Ekrani (donja navigacija)</th></tr>
<tr><td>Klijent</td><td>Početna · Trening · Ishrana · Aktivnost · Profil (+ Pretplata, Čet, Video)</td></tr>
<tr><td>Trener</td><td>Zahtevi · Klijenti · Profil (+ Detalji klijenta, Editor treninga, Editor ishrane, Čet)</td></tr>
<tr><td>Admin</td><td>Statistika, lista korisnika sa filterima i meni akcija za svakog korisnika</td></tr>
</table>
</section>
''')

# ---------------- 6 Baza
A('''
<section class="page">
<h2>6. Baza podataka (Cloud Firestore)</h2>
<p>Firestore je dokument-orijentisana NoSQL baza: podaci su u <b>kolekcijama</b> koje sadrže <b>dokumente</b>
(skup polja, slično JSON-u). Dokument može imati i podkolekcije.</p>
<table>
<tr><th>Putanja</th><th>Sadržaj</th></tr>
<tr><td><code>users/{uid}</code></td><td>name, email, <b>role</b>, trainerApproved, plan, onboardingDone, weightKg, heightCm, age, gender, goal, goalCustom, <b>trainerId</b>, trainerName, stepGoal, waterGoalMl, blocked, createdAt</td></tr>
<tr><td><code>users/{uid}/activity/{datum}</code></td><td>Jedan dokument po danu (ID = „2026-12-18“): steps, waterMl, workoutDone, mealsDone[], weightKg</td></tr>
<tr><td><code>clientRequests/{clientId}</code></td><td>Zahtev za trenera: podaci klijenta, plan, <b>status</b> (OPEN / ACCEPTED), trainerId</td></tr>
<tr><td><code>workoutPlans/{id}</code></td><td>clientId, trainerId, type (WEEKLY/DAILY), weekStart ili date, videoUrl, message, days[ { dayOfWeek, title, muscleGroups, time, exercises[ ] } ]</td></tr>
<tr><td><code>mealPlans/{id}</code></td><td>clientId, trainerId, type, targetCalories, proteinG, carbsG, fatG, days[ { meals[ ] } ]</td></tr>
<tr><td><code>chats/{clientId}</code></td><td>Zaglavlje razgovora: clientId, trainerId, lastMessage, lastSenderId, lastAt, readByClientAt, readByTrainerAt</td></tr>
<tr><td><code>chats/{clientId}/messages/{id}</code></td><td>senderId, senderName, text, createdAt</td></tr>
<tr><td><code>ratings/{clientId}</code></td><td>Ocena trenera: trainerId, clientName, stars (1–5), comment, createdAt</td></tr>
</table>
<h3>Važne odluke pri modelovanju</h3>
<ul>
<li><b>ID dokumenta nosi značenje.</b> Zahtev, čet i ocena imaju ID = ID klijenta – klijent ima najviše jedan zahtev,
jedan razgovor i jednu ocenu, a ponovni upis zamenjuje stari umesto da pravi duplikat.</li>
<li><b>Deterministički ID plana</b>: <code>{clientId}_{tip}_{period}</code> (npr. <code>abc_WEEKLY_2026-12-21</code>).
Ako trener ponovo pošalje plan za istu nedelju, stari se prepiše.</li>
<li><b>Aktivnost po danu</b> u podkolekciji – lako se čita jedan dan (početna strana) ili poslednjih 365 dana (grafikoni).</li>
<li><b>Denormalizacija</b>: <code>trainerName</code> se čuva i u korisniku, a <code>clientName</code> u četu i oceni, da se ime
prikaže bez dodatnog čitanja iz baze.</li>
<li>Planovi su ugnežđene liste (dani → vežbe/obroci) u jednom dokumentu – ceo nedeljni plan se pročita jednim čitanjem.</li>
</ul>
<h3>Primer dokumenta <code>users/{uid}</code></h3>
''' + code('''
{
  "name": "Marko Petrović",   "email": "marko@primer.com",
  "role": "CLIENT",           "plan": "PREMIUM",          "onboardingDone": true,
  "weightKg": 81.6,           "heightCm": 182,            "age": 27,  "gender": "MALE",
  "goal": "LOSE_WEIGHT",      "trainerId": "Xy7…",        "trainerName": "Jelena Jovanović",
  "stepGoal": 10000,          "waterGoalMl": 2500,        "blocked": false
}''') + '''
</section>
''')

# ---------------- 7 Pravila
A('''
<section class="page">
<h2>7. Bezbednost – Firestore pravila</h2>
<p>Aplikaciju je moguće izmeniti ili zaobići (npr. pozivati bazu direktno), zato se <b>sve provere prava pristupa
rade na serveru</b>, u Firestore pravilima (<code>firebase/firestore.rules</code>). Najvažnija pravila:</p>
<h3>Pomoćne funkcije</h3>
''' + code('''
function me() { return get(/databases/$(database)/documents/users/$(request.auth.uid)).data; }
function isAdmin() { return signedIn() && me().role == 'ADMIN'; }
function isTrainer() { return signedIn() && me().role == 'TRAINER' && me().trainerApproved == true; }
function isMyClient(clientId) {
  return isTrainer() &&
    get(/databases/$(database)/documents/users/$(clientId)).data.trainerId == request.auth.uid;
}
// Polja koja korisnik NE sme sam sebi da menja
function protectedFieldsUnchanged() {
  return !request.resource.data.diff(resource.data).affectedKeys()
    .hasAny(['role', 'trainerApproved', 'blocked', 'trainerId', 'trainerName']);
}''') + '''
<ul>
<li><b>Registracija:</b> novi korisnik može da napravi samo nalog sa ulogom CLIENT ili TRAINER i sa
<code>trainerApproved == false</code> – niko ne može sam sebi da da ulogu admina ili odobrenog trenera.</li>
<li><b>Izmena profila:</b> korisnik menja svoje podatke (težina, cilj…), ali ne i zaštićena polja (uloga, blokada, trener).</li>
<li><b>Trener vidi samo svoje klijente:</b> aktivnost, planovi i čet su dostupni samo ako je <code>isMyClient</code>.</li>
<li><b>Preuzimanje klijenta:</b> trener sme da upiše sebe kao trenera samo ako klijent još nema trenera i zahtev je OPEN.</li>
<li><b>Čet:</b> poruku šalje samo učesnik razgovora, i to u svoje ime (<code>senderId == request.auth.uid</code>),
dužine 1–1000 karaktera; poslata poruka se ne može izmeniti.</li>
<li><b>Ocena:</b> klijent ocenjuje samo trenera koji je upisan u njegov profil, ocena je ceo broj 1–5, komentar do 300 karaktera.</li>
</ul>
''' + code('''
match /ratings/{clientId} {
  allow read: if signedIn();
  allow create, update: if signedIn() && request.auth.uid == clientId
    && request.resource.data.clientId == clientId
    && request.resource.data.trainerId == me().trainerId
    && request.resource.data.stars is int
    && request.resource.data.stars >= 1 && request.resource.data.stars <= 5
    && request.resource.data.comment.size() <= 300;
  allow delete: if isAdmin();
}''') + '''
<p class="note">Prvi administrator se pravi ručno u Firebase konzoli (polje <code>role</code> → <code>ADMIN</code>), jer pravila
namerno ne dozvoljavaju da se to uradi iz aplikacije.</p>
</section>
''')

# ---------------- 8 Tokovi
A('''
<section class="page">
<h2>8. Uloge i tokovi korišćenja</h2>
<h3>Klijent</h3>
<ol>
<li>Registracija (ime, email, lozinka) ili prijava. Moguć je i reset lozinke emailom.</li>
<li>Pop-up u 3 koraka: težina, visina, godine i pol → cilj → paket (FREE / PRO / PREMIUM).</li>
<li>Ako je izabran PRO ili PREMIUM, pravi se dokument u <code>clientRequests</code> sa statusom OPEN – zahtev vide svi treneri.</li>
<li>Kada trener prihvati, u profil klijenta se upisuje <code>trainerId</code>; klijent to odmah vidi (kartica trenera na početnoj).</li>
<li>Svakog dana: koraci se broje automatski, klijent beleži vodu, odrađen trening, pojedene obroke i težinu.</li>
<li>Gleda planove (Trening, Ishrana), video za današnji trening (PREMIUM), grafikone (Aktivnost), dopisuje se sa trenerom i ocenjuje ga.</li>
</ol>
<h3>Trener</h3>
<ol>
<li>Registruje se sa uključenim prekidačem „Registrujem se kao trener“ → čeka odobrenje admina.</li>
<li>Posle odobrenja vidi listu otvorenih zahteva (cilj, mere, paket klijenta) i prihvata klijenta.</li>
<li>U detaljima klijenta: podaci, procena kalorija, grafikon težine i aktivnosti, čet.</li>
<li><b>Editor treninga</b>: bira dan, mišićne grupe na figuri tela (spreda/pozadi), vežbe iz biblioteke, serije, ponavljanja, odmor, vreme treninga i link na video vežbe. Za PREMIUM – video za današnji dan.</li>
<li><b>Editor ishrane</b>: kalkulator kalorija (nivo aktivnosti), automatski predlog obroka za svaki obrok, ručne izmene.</li>
<li>Na profilu vidi prosečnu ocenu, raspodelu ocena i komentare klijenata.</li>
</ol>
<h3>Administrator</h3>
<ol>
<li>Vidi statistiku (broj klijenata, trenera, otvorenih zahteva, trenera koji čekaju odobrenje).</li>
<li>Filtrira korisnike i iz menija (⋮) odobrava trenere, menja uloge, blokira i odblokira naloge.</li>
</ol>
<h3>Demo režim</h3>
<p>Na početnom ekranu „Pogledaj demo (bez interneta)“ → izbor uloge (klijent, trener, admin). Aplikacija se pokreće nad
<code>DemoContainer</code>-om: 10 izmišljenih korisnika, 120 dana istorije aktivnosti i težine, planovi, čet i ocene.
Sve funkcije rade (prihvatanje klijenta, slanje plana, čet, ocenjivanje), ali se ništa ne čuva. Gore se vidi oznaka
„DEMO“, a „Odjavi se“ vraća u pravu aplikaciju.</p>
</section>
''')

# ---------------- 9 Kod
A('''
<section class="page">
<h2>9. Ključni delovi koda</h2>
<h3>9.1 „Prvi trener dobija klijenta“ – Firestore transakcija</h3>
<p>Problem: dva trenera mogu istovremeno da kliknu „Prihvati“. Bez transakcije obojica bi pročitala status OPEN i obojica
bi upisala sebe. <b>Transakcija</b> čita i piše atomski: ako se dokument promeni između čitanja i pisanja, Firestore ponavlja
transakciju, pa drugi trener vidi status ACCEPTED i dobija poruku da je klijent već preuzet.</p>
''' + code('''
override suspend fun accept(clientId: String, trainer: User): Boolean {
    val requestRef = db.collection(REQUESTS).document(clientId)
    val userRef = db.collection(FirebaseUserRepository.USERS).document(clientId)
    return db.runTransaction { tx ->
        val snap = tx.get(requestRef)
        if (snap.getString("status") != RequestStatus.OPEN.name) {
            false                                   // neko je već preuzeo klijenta
        } else {
            tx.update(requestRef, mapOf("status" to RequestStatus.ACCEPTED.name, "trainerId" to trainer.uid))
            tx.update(userRef, mapOf("trainerId" to trainer.uid, "trainerName" to trainer.name))
            true
        }
    }.await()
}''') + '''
<p>Fajl: <code>data/repository/firebase/FirebaseRequestRepository.kt</code>. Isto ponašanje ima i demo verzija, što proverava test <code>onlyFirstTrainerGetsTheClient</code>.</p>

<h3>9.2 Podaci u realnom vremenu – <code>callbackFlow</code></h3>
''' + code('''
override fun observeUser(uid: String): Flow<User?> = callbackFlow {
    val reg = doc(uid).addSnapshotListener { snap, err ->
        if (err != null) { close(err); return@addSnapshotListener }
        trySend(snap?.toObject(User::class.java))       // svaka promena u bazi -> nova vrednost
    }
    awaitClose { reg.remove() }                          // kad niko ne sluša -> ugasi listener
}''') + '''
<p>Firestore javlja promene preko <i>callback</i>-a, a ostatak aplikacije radi sa Flow-ovima. <code>callbackFlow</code> je most
između ta dva sveta; <code>awaitClose</code> garantuje da se listener ukloni kad ekran više ne prikazuje podatke.</p>
</section>
''')

A('''
<section class="page">
<h3>9.3 Kalkulator kalorija (Mifflin-St Jeor)</h3>
<p>Bazalni metabolizam (BMR) je broj kalorija koje telo troši u mirovanju:</p>
<div class="formula">BMR = 10 · težina(kg) + 6,25 · visina(cm) − 5 · godine + 5 (muškarci) / − 161 (žene)</div>
<p>Ukupna dnevna potrošnja <b>TDEE = BMR · faktor aktivnosti</b> (1,2 sedentarno … 1,725 veoma aktivan). Prema cilju:
mršavljenje −500 kcal, mišići +250 kcal, dobijanje kilograma +500 kcal (najmanje 1200 kcal). Proteini 1,6–2,0 g po kg
telesne mase, masti 25% kalorija, ostatak ugljeni hidrati (1 g proteina/UH = 4 kcal, 1 g masti = 9 kcal).
Kalorije se dele po obrocima: doručak 25%, ručak 35%, užina 10%, večera 30%.</p>
''' + code('''
fun bmr(weightKg: Double, heightCm: Double, age: Int, gender: Gender): Double {
    val base = 10 * weightKg + 6.25 * heightCm - 5 * age
    return if (gender == Gender.MALE) base + 5 else base - 161
}
...
val target = when (goal) {
    Goal.LOSE_WEIGHT -> tdee - 500
    Goal.BUILD_MUSCLE -> tdee + 250
    Goal.GAIN_WEIGHT -> tdee + 500
    Goal.HEALTHY_LIFE, Goal.OTHER -> tdee
}.coerceAtLeast(1200.0)''') + '''
<p class="note">Primer: muškarac, 80 kg, 180 cm, 25 god. → BMR = 800 + 1125 − 125 + 5 = <b>1805 kcal</b>;
umereno aktivan (×1,55) → TDEE ≈ <b>2798 kcal</b>; za mršavljenje cilj ≈ <b>2298 kcal</b>. Ovaj primer proverava unit test.</p>

<h3>9.4 Trend težine – linearna regresija</h3>
<p>Poređenje samo prvog i poslednjeg merenja je nepouzdano (jedno merenje posle slavlja sve pokvari). Zato se kroz sva merenja
provlači prava <b>y = a + b·x</b> metodom najmanjih kvadrata, gde je x broj dana od prvog merenja, a y težina. Nagib b je promena u kg po danu:</p>
<div class="formula">b = Σ (xᵢ − x̄)(yᵢ − ȳ) / Σ (xᵢ − x̄)² &nbsp;&nbsp;&nbsp; trend nedeljno = 7 · b</div>
''' + code('''
fun slopePerDay(points: List<WeightPoint>): Double {
    if (points.size < 2) return 0.0
    val x0 = points.first().date
    val xs = points.map { ChronoUnit.DAYS.between(x0, it.date).toDouble() }
    val ys = points.map { it.kg }
    val mx = xs.average(); val my = ys.average()
    val num = xs.indices.sumOf { (xs[it] - mx) * (ys[it] - my) }
    val den = xs.sumOf { (it - mx) * (it - mx) }
    return if (den == 0.0) 0.0 else num / den
}''') + '''
<p>Trend se poredi sa ciljem: pri mršavljenju je zelen ako je manji od −0,05 kg nedeljno, pri dobijanju mase ako je veći od +0,05.
Razmaci između tačaka na grafikonu odgovaraju stvarnom broju dana, a linija se iscrtava animacijom.</p>
</section>
''')

A('''
<section class="page">
<h3>9.5 Brojanje koraka – senzor telefona</h3>
<p><code>TYPE_STEP_COUNTER</code> ne vraća današnje korake, nego <b>ukupan broj koraka od poslednjeg paljenja telefona</b>.
Zato aplikacija pamti „početnu vrednost“ (baseline) za svaki dan u <code>SharedPreferences</code> i računa razliku.
Ako se telefon restartuje (brojač krene od nule), dotadašnji koraci se prenose.</p>
''' + code('''
val total = event.values[0].toInt()
val day = DateUtils.todayKey()
val savedDay = prefs.getString("day", null)
var baseline = prefs.getInt("baseline", -1)
// Novi dan ili restart telefona (brojač krenuo od nule)
if (savedDay != day || baseline < 0 || total < baseline) {
    val carried = if (savedDay == day) prefs.getInt("carried", 0) + prefs.getInt("last", 0) else 0
    baseline = total
    prefs.edit().putString("day", day).putInt("baseline", baseline).putInt("carried", carried).apply()
}
val steps = prefs.getInt("carried", 0) + (total - baseline)''') + '''
<p>Koraci se upisuju u bazu najviše jednom u 20 sekundi (<code>debounce</code>), da se ne troše upisi. Potrebna je dozvola
<code>ACTIVITY_RECOGNITION</code>, koju aplikacija traži na početnoj strani. Telefoni bez senzora prikazuju poruku da senzor nije dostupan.</p>

<h3>9.6 Čet – batch upis i nepročitane poruke</h3>
<p>Poruka i „poslednja poruka“ u zaglavlju razgovora upisuju se zajedno, <b>batch</b>-om (oba upisa uspeju ili nijedan),
pa lista razgovora nikad ne zaostaje za porukama. Za nepročitane poruke se ne čuva brojač, nego vreme kada je svaka strana
poslednji put otvorila razgovor:</p>
''' + code('''
fun isUnreadFor(uid: String): Boolean {
    if (lastAt == 0L || lastSenderId == uid) return false       // svoju poruku sam već "pročitao"
    val readAt = if (uid == clientId) readByClientAt else readByTrainerAt
    return lastAt > readAt                                        // poslednja poruka je novija od mog čitanja
}''') + '''
<h3>9.7 Ocena trenera</h3>
<p>Svaki klijent ima tačno jednu ocenu (<code>ratings/{clientId}</code>) koju može da izmeni. Prosek i raspodela se računaju
iz liste ocena; neispravne vrednosti (van 1–5) se ignorišu:</p>
''' + code('''
fun from(ratings: List<Rating>): RatingSummary {
    val valid = ratings.filter { it.stars in 1..5 }
    if (valid.isEmpty()) return EMPTY
    val dist = MutableList(5) { 0 }
    valid.forEach { dist[it.stars - 1]++ }
    return RatingSummary(valid.sumOf { it.stars }.toDouble() / valid.size, valid.size, dist)
}''') + '''
</section>
''')

A('''
<section class="page">
<h3>9.8 Splash ekran i animacija logotipa</h3>
<p>Dva dela: (1) <b>SplashScreen API</b> – sistem odmah prikaže logo na tamnoj pozadini dok se aplikacija pali
(<code>installSplashScreen()</code> pre <code>super.onCreate</code>, tema <code>Theme.FiveStar.Starting</code>);
(2) <b>Compose animacija</b> ~1,8 s: teg „izleti“ (spring animacija), zvezdice se pale jedna po jedna sa razmakom od 120 ms,
pa se pojavi natpis. Za to vreme se u pozadini već proverava prijava. Logo je nacrtan kodom (Canvas), a ista geometrija je
upotrebljena i za vektorsku ikonicu aplikacije.</p>
''' + code('''
LaunchedEffect(Unit) {
    launch { dumbbell.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)) }
    delay(280)
    val starJobs = stars.mapIndexed { i, star ->
        async {
            delay(i * 120L)                                   // zvezdice jedna za drugom
            star.animateTo(1f, spring(dampingRatio = 0.4f))   // "iskok" sa odskokom
        }
    }
    delay(5 * 120L)
    launch { title.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) }
    starJobs.awaitAll()
    delay(450)
    screen.animateTo(0f, tween(280))                          // pretapanje u aplikaciju
    onFinished()
}''') + '''
<h3>9.9 Demo režim – zamena izvora podataka</h3>
''' + code('''
class FiveStarApp : Application() {
    private val firebase by lazy { FirebaseContainer(this) }
    private var demo: DemoContainer? = null

    /** Trenutni izvor podataka: Firebase ili (u demo režimu) podaci u memoriji. */
    val container: AppContainer get() = demo ?: firebase

    fun enterDemo(role: UserRole) {
        demo = DemoContainer(this, role, onExit = ::exitDemo)
        restartUi()          // nova Activity = novi ViewModel-i koji koriste novi container
    }
}''') + '''
<p><code>DemoStore</code> drži iste „kolekcije“ kao Firestore, ali kao <code>MutableStateFlow</code>. Svaka izmena odmah osveži
ekrane – isto kao snapshot listener. Na primer, demo prihvatanje klijenta poštuje isto pravilo kao transakcija.</p>

<h3>9.10 Jutarnje obaveštenje (WorkManager)</h3>
<p><code>PeriodicWorkRequest</code> na 24 h, sa početnim kašnjenjem do sledećih 8:00. Worker čita današnji plan i šalje obaveštenje,
npr. „Danas te čeka: Leđa i biceps u 18:00 (6 vežbi)“. WorkManager radi i kada je aplikacija zatvorena i posle restarta telefona.</p>
</section>
''')

# ---------------- 10 Dizajn
A(f'''
<section class="page">
<h2>10. Dizajn i korisnički interfejs</h2>
<div class="palette">
  <div style="background:#151C08;color:#F5F9DC">#151C08<br><small>pozadina</small></div>
  <div style="background:#4C621A;color:#F5F9DC">#4C621A<br><small>maslinasta</small></div>
  <div style="background:#A4C639;color:#151C08">#A4C639<br><small>akcenat</small></div>
  <div style="background:#D8EB8A;color:#151C08">#D8EB8A<br><small>svetla</small></div>
  <div style="background:#F5F9DC;color:#151C08;border:1px solid #ccc">#F5F9DC<br><small>tekst</small></div>
</div>
<ul>
<li><b>Tamna tema</b> sa „glass“ (staklenim) karticama – poluprovidna pozadina i tanka svetla ivica, po uzoru na priložene slike dizajna.</li>
<li><b>Fotografije iz priloga</b> kao pozadine ekrana (dobrodošlica, prijava, registracija, profil trenera).</li>
<li><b>Sopstvene komponente nacrtane na Canvas-u</b>: prsten napretka, flaša vode koja se puni, nedeljni stubičasti grafikon,
heatmapa aktivnosti, grafikon težine, figura tela (spreda/pozadi) za izbor mišićnih grupa, logo.</li>
<li>Paketi su vizuelno označeni (FREE / PRO / PREMIUM), a zaključane funkcije prikazuju karticu sa ponudom nadogradnje.</li>
</ul>
<div class="shots">
{shot("splash","Splash i animacija")}{shot("welcome","Dobrodošlica + demo")}{shot("dashboardWidgets","Početna – widgeti")}
</div>
</section>
<section class="page">
<div class="shots">
{shot("premiumActivity","Aktivnost (PREMIUM)")}{shot("weight","Grafikon težine")}{shot("trainerMusclePicker","Trener: izbor mišića")}
{shot("subscriptionPlans","Paketi pretplate")}{shot("chat","Čet sa trenerom")}{shot("trainerRatings","Ocene trenera")}
</div>
<p class="note">Snimci su napravljeni Paparazzi testovima (renderovanje Compose ekrana na računaru, bez emulatora) i nalaze se u <code>docs/screenshots/</code>.</p>
</section>
''')

# ---------------- 11 Testiranje
A('''
<section class="page">
<h2>11. Testiranje</h2>
<p>Pokretanje: <code>./gradlew testDebugUnitTest</code>. Svih <b>32 testa</b> prolaze.</p>
<table>
<tr><th>Test klasa</th><th>Br.</th><th>Šta proverava</th></tr>
<tr><td>NutritionCalculatorTest</td><td>5</td><td>BMR po Mifflin-St Jeor formuli, cilj za mršavljenje/mišiće, minimum 1200 kcal, raspodelu po obrocima</td></tr>
<tr><td>WeightStatsTest</td><td>5</td><td>Regresiju (tačan nagib), otpornost na jedno odstupajuće merenje, filtriranje perioda, smer u odnosu na cilj</td></tr>
<tr><td>ChatTest</td><td>4</td><td>Logiku nepročitanih poruka za klijenta i trenera</td></tr>
<tr><td>RatingTest</td><td>3</td><td>Prosek, raspodelu, zaokruživanje („4,3“), ignorisanje neispravnih ocena</td></tr>
<tr><td>DemoModeTest</td><td>6</td><td>Da demo implementacija poštuje ista pravila: samo prvi trener dobija klijenta, merge izmena, jedna ocena po klijentu, nepročitane poruke, voda i obroci</td></tr>
<tr><td>DesignScreenshotTest (Paparazzi)</td><td>9</td><td>Renderovanje ključnih ekrana i komponenti; služe i kao snimci za dokumentaciju</td></tr>
</table>
<h3>Ručno testiranje (scenario za proveru)</h3>
<ol>
<li>Registruj klijenta → popuni pop-up → izaberi PREMIUM.</li>
<li>Registruj trenera → prijavi se kao admin → odobri trenera.</li>
<li>Prijavi se kao trener → prihvati zahtev → pošalji nedeljni plan treninga, plan ishrane i video za danas.</li>
<li>Prijavi se kao klijent → proveri planove, video, čet, unesi težinu, oceni trenera.</li>
<li>Bezbednost: pokušaj da klijent menja svoju ulogu – Firestore pravila odbijaju upis.</li>
</ol>
</section>
''')

# ---------------- 12 Pokretanje
A('''
<section class="page">
<h2>12. Pokretanje projekta</h2>
<ol>
<li>Instalirati Android Studio; otvoriti folder projekta i sačekati Gradle sync (Gradle JDK: 21).</li>
<li>Firebase konzola: napraviti projekat → <i>Add app → Android</i>, package <code>com.fivestar.app</code> →
preuzeti <code>google-services.json</code> u folder <code>app/</code>.</li>
<li><i>Authentication → Sign-in method</i> → uključiti <b>Email/Password</b>.</li>
<li><i>Firestore Database → Create database</i>, zatim <i>Rules</i> → nalepiti <code>firebase/firestore.rules</code> → <i>Publish</i>.</li>
<li>(Opciono) <i>Storage</i> za otpremanje videa – na novim projektima zahteva Blaze plan; bez njega trener šalje link do videa.</li>
<li>Pokrenuti aplikaciju (▶) na telefonu (USB debugging) ili emulatoru.</li>
<li>Prvi admin: registrovati se, pa u Firestore konzoli u <code>users/{uid}</code> promeniti <code>role</code> u <code>ADMIN</code>.</li>
</ol>
<p>Za prezentaciju bez interneta: na početnom ekranu <b>„Pogledaj demo“</b>.</p>

<h2>13. Ograničenja i dalji razvoj</h2>
<ul>
<li><b>Plaćanje je simulirano.</b> Za objavu na Google Play treba povezati Google Play Billing (pretplate se tada potvrđuju na serveru).</li>
<li><b>Push obaveštenja za nove poruke</b> kada je aplikacija zatvorena zahtevaju Firebase Cloud Messaging + Cloud Functions (Blaze plan). Sada se poruke vide čim se aplikacija otvori.</li>
<li><b>Firebase Storage</b> traži Blaze plan na novim projektima; alternativa je link ka videu.</li>
<li>Brojanje koraka radi samo na telefonima koji imaju hardverski senzor koraka.</li>
<li>Ideje: integracija sa Health Connect (koraci, san, puls), deljenje napretka, grupe/izazovi, više jezika, tablet raspored.</li>
</ul>
</section>
''')

# ---------------- 14 Pitanja
qa = [
 ("Zašto ste izabrali MVVM arhitekturu?",
  "Razdvaja prikaz od logike: Compose ekran samo prikazuje stanje, ViewModel drži stanje i logiku, Repository zna za bazu. ViewModel preživljava rotaciju ekrana, kod je pregledniji i lakše se testira. Dokaz u praksi: demo režim je dodat bez izmena ekrana i ViewModel-a."),
 ("Šta je Repository obrazac i zašto interfejsi?",
  "Repository je sloj koji sakriva izvor podataka. ViewModel poziva npr. userRepository.observeUser(uid) i ne zna da li podaci dolaze iz Firestore-a ili iz memorije. Zato postoje dve implementacije (Firebase i demo) koje se biraju u AppContainer-u."),
 ("Kako ste rešili da klijenta dobije samo prvi trener?",
  "Firestore transakcijom (runTransaction): u istoj atomskoj operaciji se pročita status zahteva i, ako je OPEN, upiše ACCEPTED i trener u profil klijenta. Ako je drugi trener u međuvremenu promenio dokument, Firestore ponovi transakciju, ona vidi ACCEPTED i vrati false. Dodatno, Firestore pravila dozvoljavaju treneru upis samo ako je zahtev OPEN."),
 ("Kako aplikacija dobija podatke u realnom vremenu?",
  "Preko Firestore snapshot listenera, koje callbackFlow pretvara u Kotlin Flow. ViewModel ga pretvara u StateFlow, a Compose ekran ga čita sa collectAsStateWithLifecycle i automatski se ponovo iscrta pri svakoj promeni."),
 ("Šta ako korisnik izmeni aplikaciju i pokuša da sebi da ulogu admina?",
  "Ne može – provera je na serveru, u Firestore pravilima. Pri registraciji je dozvoljena samo uloga CLIENT/TRAINER sa trainerApproved=false, a funkcija protectedFieldsUnchanged zabranjuje korisniku da menja role, trainerApproved, blocked i trainerId."),
 ("Kako se računa preporučeni unos kalorija?",
  "Mifflin-St Jeor formulom za BMR (10·kg + 6,25·cm − 5·godine ± konstanta za pol), pomnoženom faktorom aktivnosti (TDEE), pa korigovanom prema cilju (−500 / +250 / +500 kcal). Proteini 1,6–2 g/kg, masti 25% kalorija, ostatak ugljeni hidrati."),
 ("Kako se računa trend težine i zašto ne samo razlika prve i poslednje vrednosti?",
  "Linearnom regresijom (metoda najmanjih kvadrata) kroz sva merenja; nagib prave je promena po danu, ×7 daje kg nedeljno. Razlika prve i poslednje vrednosti zavisi od samo dva merenja, pa jedno neuobičajeno merenje može potpuno da promeni rezultat; regresija ga „razblaži“."),
 ("Kako se broje koraci?",
  "Hardverskim senzorom TYPE_STEP_COUNTER preko SensorManager-a. Senzor vraća korake od paljenja telefona, pa se za svaki dan pamti početna vrednost i računa razlika; restart telefona se prepoznaje kada brojač postane manji od početne vrednosti."),
 ("Kako radi jutarnji podsetnik ako je aplikacija zatvorena?",
  "WorkManager zakazuje periodični posao na 24 h sa prvim pokretanjem u 8:00. Sistem ga izvršava i kada aplikacija nije pokrenuta, a čuva ga i posle restarta telefona. Worker pročita današnji plan i prikaže obaveštenje."),
 ("Kako se znaju nepročitane poruke?",
  "Zaglavlje razgovora čuva vreme poslednje poruke i vreme kada je svaka strana poslednji put pročitala razgovor. Poruka je nepročitana ako ju je poslala druga strana i ako je novija od mog vremena čitanja. Poruka i zaglavlje se upisuju batch-om, atomski."),
 ("Zašto Firestore a ne Realtime Database ili SQL?",
  "Firestore ima bogatije upite, bolju strukturu (kolekcije/dokumenti/podkolekcije), transakcije, offline keš i pravila bezbednosti po dokumentu. Za mobilnu aplikaciju bez sopstvenog servera je najjednostavniji izbor. SQL bi zahtevao poseban server i API."),
 ("Kako ste testirali aplikaciju?",
  "Unit testovima za logiku (kalkulator, regresija, čet, ocene, demo repozitorijumi – ukupno 23), Paparazzi testovima koji renderuju ekrane bez emulatora (9) i ručnim scenarijom na telefonu sa pravom Firebase bazom."),
 ("Šta je demo režim i kako radi?",
  "Druga implementacija istih Repository interfejsa nad podacima u memoriji (DemoStore sa MutableStateFlow). Ulaskom u demo, aplikacija zameni AppContainer i ponovo pokrene Activity, pa svi novi ViewModel-i koriste demo podatke. Radi bez interneta i ništa ne čuva."),
 ("Kako je napravljen splash ekran?",
  "SplashScreen API (androidx core-splashscreen) prikazuje logo dok se aplikacija pali, a zatim Compose animacija (Animatable, spring, tween, delay) pali zvezdice jednu po jednu. Za to vreme se paralelno proverava prijava korisnika."),
 ("Šta biste dodali da aplikacija ide u produkciju?",
  "Google Play Billing za stvarno plaćanje i proveru pretplate na serveru, Cloud Functions + FCM za push obaveštenja o porukama i novim planovima, Crashlytics za praćenje grešaka, Health Connect za podatke sa satova i više jezika."),
]
A('<section class="page"><h2>14. Pitanja za odbranu i odgovori</h2>' + ''.join(
    f'<div class="qa"><p class="q">{i}. {html.escape(q)}</p><p class="a">{html.escape(a)}</p></div>' for i,(q,a) in enumerate(qa,1)) + '</section>')

CSS = '''
@page { size: A4; margin: 18mm 17mm 18mm 17mm; }
* { box-sizing: border-box; }
body { font-family: "DejaVu Sans", "Noto Sans", Arial, sans-serif; font-size: 10.3pt; line-height: 1.5; color: #1d2410; }
h2 { font-size: 19pt; color: #2f3d10; border-bottom: 3px solid #A4C639; padding-bottom: 4px; margin: 0 0 12px; }
h2.noline { border: none; }
h3 { font-size: 12.5pt; color: #4C621A; margin: 16px 0 6px; }
p { margin: 6px 0; text-align: justify; }
ul, ol { margin: 6px 0 6px 20px; padding: 0; } li { margin: 3px 0; }
code { font-family: "DejaVu Sans Mono", monospace; font-size: 8.8pt; background: #eef4d8; padding: 1px 4px; border-radius: 3px; }
pre { background: #151C08; color: #F5F9DC; padding: 10px 12px; border-radius: 8px; font-size: 7.9pt; line-height: 1.36;
      white-space: pre-wrap; page-break-inside: avoid; margin: 8px 0; border-left: 4px solid #A4C639; }
pre code { background: none; color: inherit; padding: 0; font-size: inherit; }
table { width: 100%; border-collapse: collapse; margin: 8px 0; font-size: 9.3pt; page-break-inside: auto; }
tr { page-break-inside: avoid; }
th { background: #4C621A; color: #F5F9DC; text-align: left; padding: 5px 7px; }
td { border-bottom: 1px solid #d7e2b5; padding: 5px 7px; vertical-align: top; }
td:nth-child(n+2):nth-last-child(-n+3) { }
.note { background: #f3f8e3; border-left: 4px solid #A4C639; padding: 7px 10px; border-radius: 4px; font-size: 9.5pt; }
.formula { text-align: center; font-family: "DejaVu Serif", serif; font-size: 11pt; background: #f3f8e3; padding: 8px; border-radius: 6px; margin: 8px 0; }
.page { page-break-before: always; }
.cover { height: 261mm; background: #151C08; color: #F5F9DC; margin: -18mm -17mm 0; padding: 40mm 22mm 0; text-align: center; position: relative; }
.cover .title { font-size: 46pt; margin: 10px 0 0; letter-spacing: -1px; } .cover .title span { color: #A8D936; }
.cover .subtitle { font-size: 14pt; color: #D8EB8A; text-align: center; margin: 6px 0 40px; }
.cover-meta { text-align: left; display: inline-block; background: rgba(255,255,255,0.06); border: 1px solid rgba(255,255,255,0.18);
              border-radius: 14px; padding: 14px 22px; font-size: 11pt; }
.cover-meta p { text-align: left; margin: 4px 0; } .cover-meta b { color: #A8D936; }
.cover-note { position: absolute; bottom: 26mm; left: 22mm; right: 22mm; color: #9AA08A; text-align: center; font-size: 10pt; }
.toc { list-style: none; margin: 10px 0; font-size: 12.5pt; } .toc li { padding: 7px 0; border-bottom: 1px dotted #b9c98a; }
.toc span { display: inline-block; width: 34px; color: #4C621A; font-weight: bold; }
.diagram { margin: 10px 0; text-align: center; }
.box { border-radius: 10px; padding: 8px; font-weight: bold; margin: 0 auto; width: 78%; color: #F5F9DC; }
.box small { display: block; font-weight: normal; font-size: 8.5pt; opacity: 0.9; }
.ui { background: #4C621A; } .vm { background: #2f3d10; } .repo { background: #151C08; border: 2px solid #A4C639; }
.fb { background: #5a6b2b; width: 48%; } .demo { background: #7a8a40; width: 48%; }
.split { display: flex; justify-content: center; gap: 4%; margin-top: 8px; }
.arrow { color: #4C621A; font-size: 9pt; margin: 4px 0; }
.palette { display: flex; gap: 6px; margin: 8px 0 12px; } .palette div { flex: 1; padding: 14px 6px; border-radius: 8px; text-align: center; font-weight: bold; font-size: 9pt; }
.shots { display: flex; flex-wrap: wrap; gap: 4%; justify-content: center; }
figure { width: 27%; margin: 8px 0; text-align: center; page-break-inside: avoid; }
figure img { width: 100%; border-radius: 10px; border: 1px solid #ccd6aa; }
figcaption { font-size: 8.5pt; color: #4C621A; margin-top: 3px; }
.qa { page-break-inside: avoid; margin-bottom: 9px; }
.q { font-weight: bold; color: #2f3d10; margin-bottom: 2px; } .a { margin-top: 0; padding-left: 14px; border-left: 3px solid #D8EB8A; }
.req td:first-child { width: 36%; font-weight: 600; }
'''
out = '<!DOCTYPE html><html lang="sr-Latn"><head><meta charset="utf-8"><title>FiveStar – dokumentacija</title><style>' + CSS + '</style></head><body>' + ''.join(body) + '</body></html>'
open(os.path.join(os.path.dirname(__file__), 'FiveStar_dokumentacija.html'), 'w').write(out)
print('ok')
