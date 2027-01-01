# RedStop: uživatelská příručka

[English](GUIDE.md) | **Čeština**

Pro verzi 0.6.0-beta. Snímky ukazují aplikaci se simulovanou zásuvkou, její název a adresa jsou proto jen příklad.

Aplikace je anglicky. Názvy tlačítek a hlášení proto příručka nechává tak, jak je uvidíte na displeji, a vysvětluje je. Nejčastější
výrazy najdete ve [slovníčku](#slovníček).

**Obsah**

1. [Co potřebujete](#1-co-potřebujete)
2. [První spuštění](#2-první-spuštění)
3. [Připojení zásuvky](#3-připojení-zásuvky)
4. [Kontrola zásuvky bez papíru](#4-kontrola-zásuvky-bez-papíru)
5. [Fog test: je displej bezpečný pro váš papír?](#5-fog-test-je-displej-bezpečný-pro-váš-papír)
6. [Před každou prací](#6-před-každou-prací)
7. [Obrazovka v kostce](#7-obrazovka-v-kostce), také na [tabletu](#tablety)
8. [FOCUS: kompozice a ostření](#8-focus-kompozice-a-ostření)
9. [TEST: zkušební proužky](#9-test-zkušební-proužky)
10. [PRINT: expozice fotky](#10-print-expozice-fotky), také [v jiné velikosti](#new-print-size-fotka-v-jiné-velikosti)
11. [DEV: čas ve vývojce](#11-dev-čas-ve-vývojce)
12. [Celé zvětšování krok za krokem](#12-celé-zvětšování-krok-za-krokem)
13. [Všechna nastavení](#13-všechna-nastavení)
14. [Hlášení a problémy](#14-hlášení-a-problémy)

### Slovníček

| Na displeji | Význam |
|---|---|
| ENLARGER ON / OFF | Zvětšovák svítí / nesvítí |
| PLUG | Zásuvka |
| BASE | Základní čas, od kterého se počítají ostatní |
| STOP u čísla, například +½ STOP | Clona: +1 je dvojnásobek světla, −1 polovina |
| STOP na velkém tlačítku | Okamžité zastavení |
| F-STOP / LINEAR | Kroky v clonách / v sekundách |
| OFFSET | Posun od základního času |
| STRIP | Zkušební proužek |
| NEW PRINT SIZE | Nová velikost fotky |
| CROP | Výřez |
| SET, DONE | Potvrdit hodnotu, hotovo |
| CLOSE, CANCEL | Zavřít, zrušit |

## 1. Co potřebujete

- Telefon nebo tablet s Androidem 8.0 nebo novějším. Aplikace byla vyzkoušená na Pixelu 10 Pro s Androidem 17 a v emulátorech
  s Androidem 8, 12 a 15. Tabletové rozložení bylo vyzkoušené na Lenovu TB128XU s Androidem 13 a v emulátorech s Androidem 8
  a 17. Telefon se používá na výšku, tablet [na výšku i na šířku](#tablety).
- Pokud si můžete vybrat, vezměte zařízení s **displejem OLED**. LCD trochu svítí i tam, kde je obraz černý. Nejdřív si přečtěte
  [kapitolu 5](#5-fog-test-je-displej-bezpečný-pro-váš-papír).
- Chytrou zásuvku Shelly druhé generace nebo novější, s relé. Viz [Podporované zásuvky](#podporované-zásuvky).
- Zvětšovák s lampou, která se smí spínat v zásuvce. Pokud má váš transformátor nebo vlastní elektroniku, podívejte se nejdřív do
  jeho návodu a na nejvyšší zátěž zásuvky.
- Wi-Fi, na kterou dosáhne telefon i zásuvka. Nemusí mít internet a může to být i Wi-Fi samotné zásuvky. Bluetooth aplikace
  nepoužívá, přestože ho zásuvka má.

Kde příručka píše „telefon“, platí totéž pro tablet, pokud není uvedeno jinak.

### Podporované zásuvky

Skutečně vyzkoušená je jen Plug M Gen3. Ostatní modely mají podle dokumentace Shelly (prosinec 2026) stejné funkce. S každou
zásuvkou projděte [kontroly bez papíru](#4-kontrola-zásuvky-bez-papíru).

| Model | Funguje | Nejvyšší zátěž | Červenou LED nastaví aplikace |
|---|---|---|---|
| **Plug M Gen3** | **Vyzkoušeno** | 13 A, 3000 W | Ano |
| Plug S Gen3 | Mělo by | 12 A, 2500 W | Ano |
| Outdoor Plug S Gen3 | Mělo by | 12 A, 2500 W | Ano |
| AZ Plug | Mělo by | 12 A, 2500 W | Ano |
| Plus Plug S | Mělo by | 12 A | Ano |
| Plug US Gen4 | Mělo by | Viz návod | Ano |
| Plus Plug UK, Plus Plug IT, Plus Plug US, Plug CN Gen3 | Mělo by | Viz návod | Ne: světlo zásuvky zakryjte |
| Power Strip Gen4 | Nedoporučeno | Viz návod | Ne. Aplikace by spínala jen první zásuvku |
| **Plug PM Gen3** | **Ne** | | Nemá relé. Jen měří a spínat neumí |
| První generace, například Plug a Plug S | **Ne** | | Komunikuje jiným způsobem |

Zátěž platí pro odporové lampy, například obyčejné žárovky. Shelly své výrobky mění, zkontrolujte proto štítek své zásuvky.

### Instalace aplikace

1. V telefonu otevřete [stažení](../README.cs.md#stažení) a stáhněte APK.
2. Otevřete stažený soubor. Android se jednou zeptá, jestli smí váš prohlížeč nebo správce souborů instalovat aplikace. Povolte to.
3. Google Play Protect může napsat, že aplikaci nezná, a nabídnout kontrolu. Nechte ji doběhnout, potřebuje internet. Nebo
   rozbalte **Další podrobnosti** a zvolte, že ji chcete přesto nainstalovat.
4. Novou verzi nainstalujte přes starou. Nastavení zůstane.

**„Aplikace nebyla nainstalována“ a dál nic?** Stalo se to na jednom tabletu a důvod se neukázal. Play Protect
aplikaci právě kontroloval a účet v tabletu byl nejspíš pod dohledem rodiče.

1. Připojte se k Wi-Fi s internetem, zařízení restartujte a otevřete APK znovu ze správce souborů. Po klepnutí na Instalovat
   chvíli počkejte.
2. Zkontrolujte, že je soubor stažený celý a že máte dost místa.
3. Když je účet dětský (Google Family Link), musí rodič ve Family Linku povolit aplikace z neznámých zdrojů.
4. Poslední možnost je počítač a kabel: v možnostech pro vývojáře zapněte Ladění USB, spusťte `adb install --user 0` se
   staženým APK a Ladění USB zase vypněte.

Play Protect kvůli tomu nevypínejte.

## 2. První spuštění

Udělejte ho při normálním světle a bez otevřeného papíru.

1. Spusťte aplikaci. Android poprvé ukáže **světlé okno o zobrazení na celou obrazovku**. Potvrďte ho. Aplikace mu zabránit nemůže a
   po nové instalaci nebo vymazání dat se může objevit znovu.
2. Chcete-li si aplikaci prohlédnout bez zásuvky, otevřete SETTINGS a dole zapněte SIMULATED PLUG. V horním řádku je pak
   orámované SIMULATED a nic skutečného se nespíná. Před připojením své zásuvky ho zase vypněte.
3. V nastavení telefonu povolte aplikaci běh bez omezení baterie. Bývá to v Aplikace > RedStop > Baterie.

## 3. Připojení zásuvky

| | | |
|---|---|---|
| <img src="images/plug-offline.png" width="230" alt="PRINT s hlášením PLUG OFFLINE"> | <img src="images/find-plug.png" width="230" alt="FIND PLUG s nalezenou zásuvkou a tlačítkem USE"> | <img src="images/settings-plug.png" width="230" alt="SETTINGS s částí PLUG a stavem PLUG OK"> |
| Zatím bez zásuvky | Zásuvka nalezena | Připojeno |

Aplikace ovládá zásuvku jen po místní Wi-Fi. Vyberte jeden ze dvou způsobů:

- **A. Vaše vlastní Wi-Fi.** Zásuvku nastavte v aplikaci Shelly a telefon připojte ke stejné Wi-Fi. Internet nepotřebuje.
- **B. Wi-Fi zásuvky,** bez routeru a bez internetu. Telefon se připojí přímo k zásuvce. Nejdřív si přečtěte
  [Wi-Fi zásuvky](#wi-fi-zásuvky).

Potom:

1. Připojte telefon k vybrané Wi-Fi. Když Android upozorní, že nemá internet, zůstaňte připojení. Mobilní data mohou být zapnutá,
   aplikace vždy používá Wi-Fi.
2. Zkontrolujte, že samotná zásuvka nechce heslo (přihlášení na své webové stránce). Aplikace se zatím přihlásit neumí. Heslo
   k Wi-Fi nevadí.
3. V aplikaci klepněte na PLUG SETUP nebo nahoře na SETTINGS.
4. Klepněte na FIND PLUG, počkejte pár vteřin a u své zásuvky klepněte na USE. Hledání jen čte, nikdy nic nesepne. Když nic
   nenajde, klepněte na SEARCH AGAIN.
5. Adresu můžete zadat i sami v PLUG IP. Na vlastní Wi-Fi zásuvky je to `192.168.33.1`. Aplikace přijme jen místní adresy.
6. V horním řádku teď musí být **PLUG OK**. Pokud je tam něco jiného, podívejte se do [hlášení](#14-hlášení-a-problémy).

### Dobré vědět

- **Připojujete se jen jednou.** Aplikace si adresu zásuvky pamatuje. Když jí router přidělí jinou, použijte znovu FIND PLUG.
- **Zařízení může být víc,** například telefon a tablet. Obě ukazují stav, který hlásí zásuvka. K tisku ale používejte jen jedno:
  druhé nabízí SWITCH OFF a tím by vaši expozici ukončilo.
- **Červené světlo zásuvky svítí i po zavření aplikace,** protože je nastavené v zásuvce. Vypnete ho v SETTINGS přes
  PLUG LED (RED).

### Wi-Fi zásuvky

> **Shelly svou otevřenou Wi-Fi po 15 minutách sama vypne.** Když se to stane při práci, STOP už se k zásuvce nedostane. Běžící
> expozice skončí včas, protože ji ukončuje zásuvka, ale světlo FOCUS by zůstalo svítit.

1. Připojte telefon k Wi-Fi zásuvky. Její název začíná na Shelly. Nová zásuvka ji otevře po prvním zapojení, jinak se podívejte
   do jejího návodu.
2. V prohlížeči telefonu otevřete `http://192.168.33.1`. V nastavení najděte přístupový bod (access point), nechte ho zapnutý a dejte
   mu heslo. Bez hesla může zásuvku spínat kdokoli poblízku.
3. Připojte se znovu s heslem a pokračujte postupem výše. Adresa je `192.168.33.1`.
4. **Před skutečnou prací to vyzkoušejte:** nechte aplikaci otevřenou aspoň 20 minut. PLUG OK musí zůstat a FOCUS musí lampu pořád
   spínat. Tento způsob ještě nikdo se skutečnou zásuvkou nevyzkoušel. Pokud Wi-Fi zásuvky zmizí, použijte způsob A.

STAY OFF AFTER POWER LOSS nechte zapnuté. Po výpadku proudu pak zásuvka zůstane vypnutá a nerozsvítí zvětšovák nad otevřeným
papírem. Zásuvka si toto nastavení nechá, i když ho později v aplikaci vypnete.

## 4. Kontrola zásuvky bez papíru

Tohle je betaverze, proto jednou projděte tyto kontroly s lampou a **bez papíru**.

1. **START a STOP.** V PRINT nastavte 10 s a klepněte na START. Lampa se sama rozsvítí a zhasne. Spusťte ji znovu a klepněte na STOP:
   musí hned zhasnout. Dívejte se dál, dokud neuplyne původních 10 s. Lampa musí zůstat zhasnutá.
2. **Výpadek Wi-Fi.** Spusťte 20 s a v telefonu vypněte Wi-Fi. Lampa musí po 20 s stejně zhasnout, protože expozici ukončuje
   zásuvka, ne telefon. Potom Wi-Fi zase zapněte.
3. **Zlomky sekundy.** Naexponujte 1,0 s a potom 1,5 s a porovnejte je okem nebo na videu. Shelly neslibuje, že každá zásuvka
   zlomky dodrží.
4. **FOCUS.** Rozsviťte ve FOCUS a přejděte na jinou záložku. Světlo musí zhasnout.

Když něco z toho nevyjde, aplikaci k tisku zatím nepoužívejte a [napište nám](#jak-nahlásit-problém).

## 5. Fog test: je displej bezpečný pro váš papír?

Červený displej není automaticky bezpečný. Černobílý papír je citlivý na modré a zelené světlo a displej může trochu obojího vydávat,
i když je obraz jen červený a černý. Papír pak dostane závoj (anglicky fog).

### OLED, nebo LCD?

| | OLED, AMOLED | LCD, IPS, TFT |
|---|---|---|
| Kde bývá | Mnoho novějších telefonů, některé tablety | Většina tabletů, levnější a starší telefony |
| Černá místa | Zhasnutá, nesvítí | Bílé podsvícení za obrazem trochu prosvítá |
| Červená místa | Svítí samy červené body | Bílé světlo jde přes červený filtr, který může propustit i trochu jiných barev |
| Nižší jas | Ztmavne červená | Ztmavne celé podsvícení, takže méně svítí i černá |

**Jak svůj displej poznáte:** podívejte se na typ displeje v údajích o zařízení. Nebo otevřete aplikaci v úplné tmě a počkejte, až si
oči zvyknou. Když černá místa šedě svítí, je to LCD. U OLED nepoznáte, kde displej končí.

**Záleží i na velikosti.** Při stejném jasu dává tablet několikrát víc světla než telefon, prostě proto, že je větší.

### Zkouška

Vyzkoušejte každý druh papíru a každé zařízení, které používáte:

1. V SETTINGS > SCREEN nastavte jas, se kterým chcete pracovat.
2. Ve tmě položte na kousek papíru minci, ve skutečné pracovní vzdálenosti od telefonu. Zásuvku nechte zapojenou, ať zároveň
   vyzkoušíte i její červené světlo.
3. Počkejte aspoň tak dlouho, jak trvá celá práce s jednou fotkou, a papír vyvolejte.
4. Když je vidět obrys mince, uberte jas nebo dejte telefon dál a zkoušku zopakujte. Pokud je příčinou světlo zásuvky, vypněte
   PLUG LED (RED).

**Přísnější zkouška.** Papír, který už dostal světlo, je citlivější než čerstvý. Před krokem 2 celý list krátce naexponujte pod
zvětšovákem tak, aby po vyvolání byl světle šedý. Mince pak ukáže i slabý závoj, který byste na bílém papíře neviděli, ale který by
fotkám ubral kontrast.

### Když displej není bezpečný

- Uberte v aplikaci jas. Jakmile si oči zvyknou na tmu, často stačí pár procent.
- Dejte zařízení dál od papíru a misek nebo ho otočte tak, aby na ně nesvítilo.
- Zakryjte celý displej červenou fólií určenou pro temnou komoru. Dotyk přes tenkou fólii obvykle funguje. Obyčejná červená fólie
  může propouštět i jiné barvy, proto zkoušku zopakujte i s ní.

Zkoušku opakujte po každé změně zařízení, jasu, papíru nebo místa.

Panchromatické materiály displej nesmějí vidět vůbec.

## 6. Před každou prací

- Zapněte režim Nerušit.
- Zapněte režim Letadlo a potom znovu Wi-Fi.
- Telefon nabijte a **odpojte od nabíječky**: nabíjení může rozsvítit displej.
- Na tabletu zamkněte otáčení, pokud ho nechcete používat, a zkontrolujte, že na jeho rámečku nic nesvítí.
- K tisku používejte jen jedno zařízení, viz [Dobré vědět](#dobré-vědět).
- U otevřeného papíru netahejte prstem od okraje displeje. Android by na chvíli ukázal vlastní lišty a ty nejsou červené.
- Spusťte aplikaci a před otevřením papíru počkejte na PLUG OK.

## 7. Obrazovka v kostce

<img src="images/print-fstop.png" width="230" alt="PRINT v režimu F-STOP">

- **Horní řádek:** vlevo spojení se zásuvkou, vpravo stav zvětšováku, jak ho hlásí zásuvka. Uprostřed je SETTINGS (nastavení)
  s ozubeným kolem, během expozice zamčené. Úzký telefon ukazuje jen kolo.
- **Záložky:** FOCUS, TEST, PRINT a DEV. Aplikace se otevírá na FOCUS, pokud zrovna neběží expozice, test nebo DEV.
- **Velké tlačítko dole** spouští a zastavuje. START má tenký rámeček a ukazuje svůj čas. STOP má silný rámeček a čtvereček a
  reaguje hned při dotyku.
- **Vyplněné** znamená vybrané. **Tmavě červené** teď nejde použít.
- **Moc tmavé?** Klepněte třikrát rychle na horní řádek vedle tlačítka SETTINGS. Jas se vrátí na 15 %.

Funguje i klávesnice: ENTER nebo SPACE je START a STOP. Totéž můžete v SETTINGS povolit tlačítkům hlasitosti. Ve FOCUS umějí klávesy
světlo jen zhasnout, nikdy rozsvítit.

### Zavření aplikace

Tlačítko na zavření tu není. Aplikaci opustíte jako každou jinou, gestem nebo tlačítkem Domů. Dělejte to, jen když je papír schovaný,
protože Android ukáže své světlé obrazovky.

- Světlo FOCUS hned zhasne.
- Běžící expozice skončí včas, protože ji ukončuje zásuvka.
- Test proužků lampu znovu nerozsvítí, dokud se nevrátíte.
- DEV běží dál, ale Android může jeho signály zpozdit. Když aplikaci odsunete z posledních aplikací, DEV skončí bez signálu.

### Tablety

Všechno v této příručce funguje na tabletu stejně, jen je to na displeji jinde.

**Na šířku** je vlevo čas a jedno velmi velké tlačítko. To je vždy další krok a nikdy se nestěhuje: START, STOP, TURN ON, USE, SET nebo
DONE. Vpravo je všechno, co se nastavuje, a také hlášení.

| | |
|---|---|
| <img src="images/tablet-focus.png" width="400" alt="FOCUS na tabletu, zvětšovák svítí"> | <img src="images/tablet-print.png" width="400" alt="PRINT na tabletu na šířku"> |
| FOCUS | PRINT |
| <img src="images/tablet-setup.png" width="400" alt="Nastavení proužků na tabletu"> | <img src="images/tablet-test.png" width="400" alt="TEST na tabletu během expozice"> |
| TEST: celé nastavení na jedné obrazovce | TEST: expozice proužku |
| <img src="images/tablet-pick.png" width="400" alt="Hotový test na tabletu s vybraným proužkem"> | <img src="images/tablet-dev.png" width="400" alt="Spuštěný DEV na tabletu"> |
| TEST: výběr nejlepšího proužku | DEV |
| <img src="images/tablet-settings.png" width="400" alt="SETTINGS na tabletu ve dvou sloupcích"> | |
| SETTINGS ve dvou sloupcích | |

V TEST je tabulka vpravo a pod ní END nebo NEW. Klepněte na nejlepší proužek: jeho čas se ukáže vlevo a velké tlačítko ho přenese do
PRINT.

**Na výšku** má tablet stejné rozložení jako telefon, jen větší:

<img src="images/tablet-upright.png" width="300" alt="PRINT na tabletu na výšku">

**Otáčení.** Tablet můžete otočit kdykoli, i když lampa svítí: nic se nezastaví ani nespustí znovu. START je po otočení chvíli zamčený,
abyste ho nestiskli omylem. Když se obraz neotáčí, povolte otáčení v Androidu. Když otáčení nechcete, zamkněte ho tam. Telefon zůstává
vždy na výšku.

**Kam tablet dát.** Postavte ho tak, aby nesvítil na papír ani na misky, a dál od mokré části. Dává víc světla než telefon a většina
tabletů má LCD: nejdřív udělejte [fog test](#5-fog-test-je-displej-bezpečný-pro-váš-papír).

Na skutečném tabletu bylo rozložení, otáčení a ovládání zásuvky vyzkoušené na Lenovu TB128XU s Androidem 13. Fog test na něm proveden
nebyl. Pokud používáte jiný tablet, [napište nám](#jak-nahlásit-problém) prosím model a jak to dopadlo.

## 8. FOCUS: kompozice a ostření

<img src="images/focus.png" width="230" alt="FOCUS se zapnutým zvětšovákem">

1. Otevřete FOCUS a klepněte na TURN ON (rozsvítit).
2. Nastavte kompozici a zaostřete.
3. Klepněte na TURN OFF (zhasnout).

Světlo zhasne také samo po 300 s (změníte v SETTINGS > FOCUS AUTO OFF) a hned, jak otevřete jinou záložku nebo SETTINGS, zamknete
telefon nebo aplikaci opustíte.

## 9. TEST: zkušební proužky

### Nastavení

| | |
|---|---|
| <img src="images/test-ready.png" width="230" alt="TEST připravený ke spuštění, tabulka pěti proužků"> | <img src="images/test-base.png" width="230" alt="Panel BASE TIME v režimu F-STOP"> |
| Připraveno ke spuštění | Panel BASE |
| <img src="images/test-setup.png" width="230" alt="Nastavení proužků v F-STOP s posuvníkem"> | <img src="images/test-setup-auto.png" width="230" alt="Nastavení proužků s AUTO a tmavou pauzou"> |
| Počet proužků a krok | AUTO a tmavá pauza |
| <img src="images/test-setup-linear.png" width="230" alt="Nastavení proužků v LINEAR, krok je BASE"> | |
| LINEAR: krok je BASE | |

1. Otevřete TEST. Dvě pole s trojúhelníkem otevírají nastavení.
2. Klepněte na **BASE** a nastavte čas, který by podle vás mohl být správný. Tady také vyberete druh kroků:
   - **F-STOP:** proužky se liší o stejný díl clony, takže kroky vypadají na papíře rovnoměrně. Hodí se pro většinu testů.
   - **LINEAR:** proužky se liší o stejný počet sekund.
3. Klepněte na **pole vedle** a vyberte:

| Nastavení | Možnosti | Význam |
|---|---|---|
| STRIPS | 2 až 10 | Počet proužků. Táhněte posuvník nebo na něj klepněte. LONGEST je celkový čas nejdelšího proužku |
| STEP BETWEEN STRIPS | F-STOP: 1, ½, ⅓, ¼, ⅛ clony. LINEAR: BASE, 1 s, 2 s nebo SET | Krok mezi proužky. Začněte s ½ clony, na druhý, jemnější test vezměte menší krok. Sekundy jsou popsané níž |
| BASE IS | STRIP 1 nebo THE MIDDLE STRIP | Kde leží základní čas: na prvním, nebo na prostředním proužku. Při sudém počtu tlačítko proužek pojmenuje, například STRIP 6 z 10 |
| EXPOSURES | CUMULATIVE nebo SEPARATE | Sčítané, nebo samostatné expozice, viz níž |
| STARTING THE STRIPS | MANUAL nebo AUTO | Ruční, nebo automatické spouštění, viz níž |
| DARK PAUSE | 3, 5, 7, 10, 15 nebo 30 s | Jen pro AUTO: čas na posunutí kartonu |

**Kroky v LINEAR.** S volbou **BASE** se krok vždy rovná základnímu času a mění se s ním. V CUMULATIVE pak každý START dá stejnou
expozici jako klasické hodiny: BASE 3 s a pět proužků dají 3, 6, 9, 12 a 15 s. **SET** otevře klávesnici pro libovolný krok od 0,3 do
60 s. Tlačítko pak ukazuje hodnotu a dalším klepnutím ji změníte.

Prostřední proužek jde v LINEAR vybrat, jen když nejkratší proužek dostane aspoň 0,3 s, tedy nikdy s krokem BASE. Jinak se BASE přesune
na STRIP 1. Vaše volba se vrátí, jakmile to časy dovolí.

**CUMULATIVE** začíná s celým papírem odkrytým. Po každé expozici zakryjete další proužek, takže se expozice sčítají. Je to rychlé a
karton se posouvá jen jedním směrem.

**SEPARATE** dá každému proužku celý čas v jediné expozici, ostatní jsou přitom zakryté. Lampa se pak chová jako u konečné fotky, takže je
to lepší pro krátké časy. V CUMULATIVE se lampa rozsvěcí při každém kroku znovu a fotka z jedné expozice může vyjít o něco tmavší než
proužek.

Když časy nevycházejí, například by byl některý proužek kratší než 0,3 s, obrazovka to napíše a test se nespustí. Změňte krok nebo BASE,
uberte proužky, nebo ve F-STOP nastavte BASE IS na STRIP 1.

### Ruční spouštění (MANUAL)

<img src="images/test-between.png" width="230" alt="TEST mezi dvěma proužky, COVER STRIP 1">

1. Položte papír do maskovacího rámu a klepněte na START.
2. Když lampa zhasne, obrazovka řekne, co s kartonem. COVER STRIP 1 znamená zakrýt proužek 1. V SEPARATE řekne, který proužek
   odkrýt.
3. Posuňte karton a klepněte znovu na START. Opakujte až do posledního proužku.

Chcete-li skončit dřív, klepněte mezi dvěma proužky na END.

### Automatické spouštění (AUTO)

<img src="images/test-auto-pause.png" width="230" alt="Tmavá pauza v AUTO s odpočtem">

1. Klepněte jednou na START.
2. Po každém proužku zůstane lampa po dobu tmavé pauzy zhasnutá. Mezitím posuňte karton. Poslední tři vteřiny pípají.
3. Další proužek se spustí sám, až do posledního.

Když aplikaci opustíte nebo zásuvka neodpoví, AUTO už lampu samo nerozsvítí a počká na START.

### STOP

STOP zhasne lampu, zruší všechny zbývající proužky a ukončí test, v MANUAL i AUTO. Přerušený proužek nejde použít. Vezměte nový papír a
klepněte na NEW.

### Výběr nejlepšího proužku

| | |
|---|---|
| <img src="images/test-pick.png" width="230" alt="Hotový test s vybraným proužkem"> | <img src="images/test-stopped.png" width="230" alt="Zastavený test, vybrat jde jen dokončený proužek"> |
| Hotový test | Zastavený test: vybrat jdou jen dokončené proužky |

1. Proužek vyvolejte a posuďte při normálním světle. Výsledky zůstanou na obrazovce, i když aplikaci zavřete.
2. Klepněte na řádek nejlepšího proužku.
3. Klepněte na USE ... IN PRINT. Aplikace otevře PRINT s tímto časem.
4. Na další test klepněte na NEW.

## 10. PRINT: expozice fotky

| | | |
|---|---|---|
| <img src="images/print-linear.png" width="230" alt="PRINT v režimu LINEAR"> | <img src="images/keypad.png" width="230" alt="Klávesnice pro zadání času"> | <img src="images/print-running.png" width="230" alt="Běžící expozice s tlačítkem STOP"> |
| LINEAR: sekundy | Zadání času | Expozice běží |

1. Vyberte **F-STOP** nebo **LINEAR**. Čas při přepnutí zůstane stejný.
2. Nastavte čas:
   - Klepněte na BASE ... EDIT (v LINEAR je to ENTER TIME) a zadejte ho. PREV je předchozí čas.
   - Nebo ho měňte tlačítky − a +. Když je podržíte, mění se dál. Ve F-STOP ukazují čas, který byste dostali, v LINEAR je jeden krok
     0,1 nebo 1 s.
3. Vložte papír a klepněte na START. Zbývající čas se odpočítává.
4. STOP ukončí expozici dřív. Aplikace nikdy sama v expozici nepokračuje ani ji neopakuje.

Ve F-STOP si aplikace nechává BASE a přičítá OFFSET. Příklad: BASE 10 s a OFFSET +½ dají 14,1 s, +1 dá 20 s. Změny se tak dobře zapisují
a opakují i při jiné velikosti. Posun může být až 5 clon na obě strany.

Čas může být od 0,3 do 900 s, BASE zadané ve F-STOP nejvýš 600 s.

**4 s COUNT-IN** v SETTINGS přidá čtyři pípnutí před rozsvícením, abyste si stihli připravit ruce na nadržování.

### NEW PRINT SIZE: fotka v jiné velikosti

| | | |
|---|---|---|
| <img src="images/new-size.png" width="230" alt="NEW PRINT SIZE se starou a novou fotkou"> | <img src="images/new-size-paper.png" width="230" alt="Seznam papírů v cm s tlačítky SET a CROP"> | <img src="images/new-size-crop.png" width="230" alt="Klávesnice pro delší stranu celého obrazu"> |
| Nový čas | Výběr papíru | Výřez |

Máte dobrou fotku a chcete ji větší, menší nebo s jinou clonou. NEW PRINT SIZE odhadne nový čas.

1. V PRINT klepněte na BASE ... EDIT (v LINEAR je to ENTER TIME), v TEST na BASE a ENTER TIME. Potom vlevo nahoře na **NEW PRINT SIZE**.
2. Zkontrolujte **OLD TIME**, tedy čas staré fotky. Je tam právě nastavený čas, klepnutím zadáte jiný.
3. Vyberte **NEGATIVE**, formát negativu.
4. Klepněte na papír u **OLD PRINT** (stará fotka) a **NEW PRINT** (nová fotka) a vyberte velikosti. CM a IN přepínají seznam.
5. Tlačítky − a + nastavte clony objektivu. Nová se mění se starou, dokud ji nezměníte sami. Stejná clona u obou čas nemění, takže je
   můžete nechat být.
6. Klepněte na **USE ... AS BASE**. Čas se stane základním a OFFSET bude 0. Lampa se nerozsvítí.
7. **Udělejte nový zkušební proužek.** Výsledek je odhad a větší fotka často potřebuje i jiný kontrast.

Ohnisko objektivu není potřeba: při stejné velikosti a stejném clonovém čísle čas skoro nemění.

**Jiná velikost papíru.** Klepněte na SET a zadejte šířku (PAPER WIDTH) a výšku (PAPER HEIGHT). Aplikace si pamatuje jeden rozměr v cm a
jeden v palcích. První klepnutí ho vybere, další ho změní.

**CROP: na papíře je jen výřez.** Zvětšovák pořád promítá celý negativ, takže čas závisí na velikosti celého obrazu, ne na papíru.

1. Ve FOCUS rozsviťte a nastavte výřez.
2. Změřte delší stranu **celého** promítnutého obrazu, i to, co je mimo papír. Zhasněte.
3. V NEW PRINT SIZE otevřete papír, klepněte na CROP a zadejte ji.

Když se delší strana nevejde na desku, změřte kratší a u kinofilmu ji vynásobte 1,5. CROP nepotřebujete, když je na obou fotkách stejná část
negativu: stačí vybrat papíry. A když jen vyměníte papír a hlavou zvětšováku nehnete, čas zůstane stejný.

U kondenzorového zvětšováku a u časů nad minutu může být odhad méně přesný. Jak se počítá: [NEW-SIZE.md](NEW-SIZE.md) (anglicky).

<img src="images/tablet-new-size.png" width="400" alt="NEW PRINT SIZE na tabletu na šířku">

## 11. DEV: čas ve vývojce

| | |
|---|---|
| <img src="images/dev-running.png" width="230" alt="Spuštěný DEV se zapnutým opakováním"> | <img src="images/dev-stopped.png" width="230" alt="Zastavený DEV, STOPPED AT 0:22"> |
| Běží, opakování zapnuté | Zastaveno ručně |

1. Vyberte 1:00, 1:30 nebo 2:00, nebo přes SET nastavte libovolný čas od 0:01 do 60:00. Kroky tlačítek − a + jsou 1, 5, 10 a 30 s.
2. Vložte papír do vývojky a jednou klepněte na tlačítko se šipkou.
3. Jedna otočka hodin je celý čas, velké číslo je zbývající čas. Klepnutím na čtvereček skončíte dřív. STOPPED AT pak ukáže, jak dlouho
   byl papír ve vývojce.

Pauza tu není. Po každém spuštění, zastavení a konci aplikace 0,6 s ignoruje klepnutí, takže náhodné dvojité klepnutí nevadí.

**REPEAT** je tlačítko s kulatou šipkou. Vyplněné znamená zapnuté. Čas se pak spouští sám znovu, například když vyvoláváte víc fotek za
sebou. Hodiny ukazují kolo a celkový čas. Když REPEAT za běhu vypnete, bude současné kolo poslední.

**Co uslyšíte**

| Signál | Význam |
|---|---|
| Krátké nižší pípnutí | Půlminuta |
| Delší vyšší pípnutí | Celá minuta |
| Koncový signál jednou | Kolo skončilo a začalo další |
| Koncový signál třikrát | Čas skončil |

Čas do 30 s má jen koncový signál. U časů nad 10 minut mají hodiny dlouhou značku každých pět minut.

Časovač běží dál, i když přejdete na jinou záložku, a záložka DEV ukazuje zbývající čas. Telefon nezamykejte: Android může pípání ve
spánku zpozdit.

## 12. Celé zvětšování krok za krokem

1. Připravte telefon ([Před každou prací](#6-před-každou-prací)) a počkejte na PLUG OK.
2. **FOCUS:** nastavte kompozici, zaostřete a světlo zhasněte.
3. **TEST:** BASE 10 s, F-STOP, 5 proužků, ½ clony, CUMULATIVE. Naexponujte proužky.
4. **DEV:** spusťte časovač, jakmile jde proužek do vývojky.
5. Proužek ustalte a posuďte při normálním světle. Papír mějte přitom bezpečně schovaný.
6. **TEST:** klepněte na nejlepší řádek a na USE ... IN PRINT. Když je správný čas mezi dvěma proužky, vezměte bližší a v PRINT ho opravte,
   například o ¼ clony.
7. **PRINT:** vložte celý list a klepněte na START.
8. **DEV:** vyvolávejte fotku stejně dlouho jako proužek.
9. Zapište si BASE a OFFSET.

## 13. Všechna nastavení

| | |
|---|---|
| <img src="images/settings-exposure.png" width="230" alt="SETTINGS, expozice, displej a zvuk"> | <img src="images/settings-about.png" width="230" alt="SETTINGS, servis a informace o aplikaci"> |

| Nastavení | Co dělá | Nová instalace |
|---|---|---|
| FIND PLUG, PLUG IP | Připojení zásuvky | `192.168.33.1` |
| PLUG LED (RED) | Slabé červené světlo na zásuvce, ať lampa svítí, nebo ne. OFF = zásuvka nesvítí | ON |
| STAY OFF AFTER POWER LOSS | Po návratu proudu zůstane zásuvka vypnutá | ON |
| FOCUS AUTO OFF | Samočinné zhasnutí po 60, 120, 180, 300, 420 nebo 600 s | 300 s |
| RELAY OFFSET | Oprava každé expozice až o ±500 ms. Plus čas přidává | 0 ms |
| 4 s COUNT-IN | Čtyři pípnutí před expozicí, kterou spustíte sami | OFF |
| VOLUME KEYS = START / STOP | Tlačítka hlasitosti fungují jako hlavní tlačítko. Hlasitost v aplikaci nikdy nemění | OFF |
| BRIGHTNESS | Jas 1 až 100 %, jen v aplikaci | 10 % |
| VOLUME | Hlasitost médií v telefonu | podle telefonu |
| 1 s METRONOME | Tiknutí každou sekundu expozice | ON |
| START / END BEEP | Pípnutí na začátku a konci expozice | ON |
| SIMULATED PLUG | Vyzkoušení aplikace bez zásuvky | OFF |

**RELAY OFFSET** může u běžných časů zůstat na 0. Měňte ho, jen když máte změřeno, že lampa svítí moc dlouho nebo moc krátce. Přičítá se ke
každé jednotlivé expozici, tedy i ke každému proužku testu.

## 14. Hlášení a problémy

| Uvidíte | Co to znamená | Co dělat |
|---|---|---|
| PLUG OFFLINE | Zásuvka neodpovídá | Zkontrolujte Wi-Fi v telefonu a napájení zásuvky, potom PLUG SETUP > FIND PLUG |
| AUTH ERROR | Zásuvka má heslo | Zrušte ho v aplikaci Shelly nebo na webové stránce zásuvky |
| BAD GEN1 | Zásuvka první generace | Není podporovaná |
| NO RELAY | Zařízení neumí spínat, například Plug PM | Použijte zásuvku s relé, viz [Podporované zásuvky](#podporované-zásuvky) |
| AUTO TIMER ON | Zásuvka má vlastní časovač, který by expozice kazil | Klepněte na DISABLE AUTO TIMERS |
| VERIFY PLUG | Aplikace teď nemůže potvrdit stav lampy | Podívejte se na lampu a počkejte, až zásuvka odpoví |
| ENLARGER ON | Lampa svítí, i když nic neběží | Klepněte na SWITCH OFF |
| BULB CHECK | Lampa skoro nic neodebírá | Zkontrolujte žárovku a vypínač zvětšováku. Může to způsobit i LED lampa |
| NOT STARTED · NO ANSWER | Lampa se nerozsvítila | Papír je v pořádku. Spusťte znovu |
| CHECK PAPER | Expozici se nedá věřit | Tento papír nepoužívejte. Pokračujte klepnutím na OK |
| PLUG TIMER SET TO ... | Zásuvka přijala jiný čas, než aplikace chtěla | Tento papír nepoužívejte. Zopakujte kontrolu zlomků v [kapitole 4](#4-kontrola-zásuvky-bez-papíru) |
| TOO SHORT, TOO LONG | Čas je mimo povolený rozsah | Změňte čas nebo krok |

### STOP FAILED

<img src="images/stop-failed.png" width="230" alt="Obrazovka STOP FAILED">

Zásuvka nepotvrdila vypnutí, takže lampa může pořád svítit.

1. Podívejte se na lampu. **Když svítí, vytáhněte ji ze zásuvky.**
2. Aplikace posílá vypnutí dál a obrazovku sama zavře, jakmile ho zásuvka potvrdí. OFF ho pošle hned znovu.
3. Když lampa nesvítí a chcete pokračovat, klepněte na LIGHT IS OFF. Aplikace to na pozadí zkouší dál a START zůstane zamčený, dokud
   zásuvka vypnutí nepotvrdí.

### Jak nahlásit problém

1. Otevřete SETTINGS > ABOUT > DIAGNOSTICS a klepněte na COPY. Červené okno ukáže, co se zkopíruje: verze, údaje o zařízení a zásuvce a
   poslední události STOP FAILED. Není v tom žádná adresa ani název Wi-Fi.
2. Klepněte na COPY ještě jednou. Od Androidu 13 se přitom může ukázat **světlé systémové okno**, dělejte to proto dál od otevřeného
   papíru.
3. Na https://github.com/KU13AR/RedStop/issues založte hlášení, vložte text a popište, co jste dělali a co se stalo. Můžete psát česky
   nebo anglicky.
