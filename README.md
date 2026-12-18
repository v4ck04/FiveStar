# FiveStar ★★★★★

Fitnes aplikacija za Android – **Kotlin + Jetpack Compose + Firebase**.
Klijent dobija personalnog trenera, planove treninga i ishrane i prati svoju dnevnu aktivnost.

Autor: **Vladica Rizić**

| Splash | Uvodni ekran | Početna | Aktivnost (PREMIUM) | Trener: plan treninga | Paketi | Čet | Težina | Ocene trenera |
|---|---|---|---|---|---|---|---|---|
| ![](docs/screenshots/splash.png) | ![](docs/screenshots/welcome.png) | ![](docs/screenshots/dashboardWidgets.png) | ![](docs/screenshots/premiumActivity.png) | ![](docs/screenshots/trainerMusclePicker.png) | ![](docs/screenshots/subscriptionPlans.png) | ![](docs/screenshots/chat.png) | ![](docs/screenshots/weight.png) | ![](docs/screenshots/trainerRatings.png) |

📄 **Dokumentacija za odbranu:** [docs/FiveStar_dokumentacija.pdf](docs/FiveStar_dokumentacija.pdf)

## Funkcionalnosti

**Uloge:** klijent, personalni trener, administrator.

| | FREE | PRO | PREMIUM |
|---|:-:|:-:|:-:|
| Registracija / prijava, pop-up sa težinom, visinom i ciljem | ✔ | ✔ | ✔ |
| Početna: koraci (senzor), voda, dnevni napredak, podsetnici | ✔ | ✔ | ✔ |
| Grafikon težine (30 dana / 3 meseca / sve, trend nedeljno) | ✔ | ✔ | ✔ |
| Personalni trener (prvi trener koji prihvati zahtev) | | ✔ | ✔ |
| Čet sa personalnim trenerom | | ✔ | ✔ |
| Ocena trenera (1–5 zvezdica + komentar) | | ✔ | ✔ |
| Plan treninga za sledeću nedelju | | ✔ | ✔ |
| Plan ishrane za sledeću nedelju | | ✔ | ✔ |
| Nedeljno praćenje aktivnosti (grafikon) | | ✔ | ✔ |
| Video trening od trenera za svaki dan | | | ✔ |
| Obroci koje trener izračuna za taj dan (kalkulator kalorija) | | | ✔ |
| Svakodnevno praćenje (heatmapa, niz dana, dnevni zapisi) | | | ✔ |

**Trener:** vidi otvorene zahteve → prihvata klijenta (Firestore transakcija garantuje da klijenta dobija samo prvi) →
pravi nedeljne planove (izbor mišićnih grupa na figuri tela, biblioteka vežbi, link na video vežbe),
za PREMIUM otprema video i koristi kalkulator (Mifflin-St Jeor) sa automatskim predlogom obroka; prati aktivnost klijenta.

**Grafikon težine:** klijent unosi težinu (dnevno ili po želji). Trend u kg nedeljno računa se linearnom regresijom
(metoda najmanjih kvadrata) i poredi sa ciljem; trener vidi isti grafikon u detaljima klijenta.

**Čet:** klijent i njegov trener razmenjuju poruke u realnom vremenu. Nepročitane poruke su označene
(ikonica na početnoj strani klijenta, istaknuta kartica u trenerovoj listi klijenata).

**Ocena trenera:** klijent ocenjuje svog trenera sa 1–5 zvezdica i komentarom (jedna ocena po klijentu, može da se izmeni).
Trener na profilu vidi prosek, raspodelu ocena i komentare; klijent vidi prosek na kartici trenera.

**Demo režim:** dugme „Pogledaj demo (bez interneta)“ na početnom ekranu otvara aplikaciju kao klijent, trener ili admin
sa izmišljenim podacima u memoriji – bez Firebase-a. Izlaz: „Odjavi se“. Korisno na prezentaciji ako zakaže mreža.

**Admin:** pregled svih korisnika i statistika, odobravanje trenera, promena uloga, blokiranje naloga.

**Podsetnici:** svakog jutra u 8h obaveštenje sa današnjim treningom (WorkManager).

## Struktura projekta

```
app/src/main/java/com/fivestar/app/
├── FiveStarApp.kt, MainActivity.kt, AppContainer.kt   ← start aplikacije i "ručni" DI
├── data/model/        ← User, ClientRequest, WorkoutPlan, MealPlan, DailyActivity, enumi, biblioteka vežbi/obroka
├── data/repository/   ← interfejsi repozitorijuma (Repositories.kt)
│   └── firebase/      ← implementacija nad Firebase-om (Auth, Firestore, Storage)
├── data/demo/         ← implementacija u memoriji za demo režim (DemoStore + demo repozitorijumi)
├── util/              ← NutritionCalculator, StepCounter, Reminders, DateUtils
└── ui/
    ├── theme/         ← boje (paleta #151C08 #4C621A #A4C639 #D8EB8A #F5F9DC), tipografija
    ├── components/    ← "glass" kartice, prsten koraka, flaša vode, grafikoni, heatmapa, figura tela
    ├── navigation/    ← Root: izbor ekrana prema ulozi korisnika
    ├── auth/  onboarding/  client/  trainer/  admin/  chat/  rating/
firebase/              ← firestore.rules, storage.rules
docs/                  ← plan aplikacije, referentne slike dizajna, snimci ekrana
```

Arhitektura: **MVVM** – Compose ekrani → ViewModel (StateFlow) → Repository (interfejs) → Firebase ili demo podaci.
`AppContainer` odlučuje koja implementacija se koristi (`FirebaseContainer` / `DemoContainer`).
Podaci se osvežavaju u realnom vremenu (Firestore snapshot listeneri → Kotlin Flow).

### Baza (Cloud Firestore)

```
users/{uid}                      ime, email, role, plan, težina, visina, godine, pol, cilj, trainerId…
users/{uid}/activity/{datum}     koraci, voda, workoutDone, mealsDone
clientRequests/{clientId}        zahtev za trenera: status OPEN/ACCEPTED, trainerId
workoutPlans/{id}                WEEKLY (7 dana) ili DAILY (1 dan + videoUrl)
mealPlans/{id}                   WEEKLY ili DAILY, ciljne kalorije i makroi
chats/{clientId}                 razgovor klijent–trener: poslednja poruka, vreme čitanja za obe strane
chats/{clientId}/messages/{id}   senderId, senderName, text, createdAt
ratings/{clientId}               ocena trenera: trainerId, stars (1–5), comment, createdAt
```

## Pokretanje (Android Studio)

1. Otvori folder projekta u Android Studiju (Ladybug ili noviji) i sačekaj Gradle sync.
2. **Firebase** – [console.firebase.google.com](https://console.firebase.google.com):
   1. Napravi projekat → *Add app* → Android, package name: `com.fivestar.app`.
   2. Preuzmi `google-services.json` i stavi ga u folder `app/`.
   3. *Authentication* → *Sign-in method* → uključi **Email/Password**.
   4. *Firestore Database* → *Create database* → zatim *Rules*: nalepi sadržaj `firebase/firestore.rules` → *Publish*.
   5. *Storage* (za otpremanje videa) → nalepi `firebase/storage.rules`.
      Napomena: Storage na novim projektima zahteva Blaze plan; bez njega trener može da nalepi **link** do videa (YouTube/Instagram/Drive).
3. Pokreni aplikaciju (▶) na telefonu ili emulatoru.
4. **Prvi administrator:** registruj se u aplikaciji, pa u Firestore konzoli u `users/{tvoj uid}` promeni `role` u `ADMIN`.
   Treneri se registruju preko prekidača „Registrujem se kao trener“, a admin ih odobrava.

Testovi: `./gradlew testDebugUnitTest` (kalkulator kalorija, nepročitane poruke, statistika težine, ocene, demo režim),
snimci ekrana: `./gradlew recordPaparazziDebug`.

## Slike

Fotografije iz `drawable-nodpi`: `bg_highfive_bw` (uvodni ekran), `bg_treadmill_highfive` (prijava), `bg_gym` (registracija, treninzi),
`bg_boxing_trainer` (profil trenera), `bg_ems_training` (pretplata). Referentne slike dizajna su u `docs/design-reference/`.
