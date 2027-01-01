# RedStop - expoziční hodiny pro temnou komoru

[English](README.md) | **Čeština**

Offline expoziční hodiny ke zvětšováku pro telefony a tablety s Androidem, s časy v sekundách i v clonách. Zvětšovák spínají
přes chytrou zásuvku Shelly Gen2+ po místní Wi-Fi: bez internetu, cloudu, účtu a reklam. Celá aplikace je čistě červená na
černé.

Aplikace je anglicky. Všechna tlačítka a hlášení vysvětluje česká příručka.

**Betaverze (0.6.0).** Byla vyzkoušená se skutečnou zásuvkou a lampou, ale ještě ne při celém zvětšování s papírem. Nejdřív si ji
zkuste se SIMULATED PLUG (simulovanou zásuvkou). Než se na ni spolehnete, ověřte si svou zásuvku bez papíru.

**[Příručka se snímky](docs/GUIDE.cs.md)**: zapojení, postupy krok za krokem, všechna nastavení a hlášení.

| TEST | PRINT | DEV |
|---|---|---|
| <img src="docs/images/test-pick.png" width="230" alt="Hotový test proužků s vybraným nejlepším proužkem"> | <img src="docs/images/print-fstop.png" width="230" alt="PRINT v režimu F-STOP"> | <img src="docs/images/dev-running.png" width="230" alt="Časovač vyvolávání se zapnutým opakováním"> |

Na tabletu na šířku je vlevo čas a jedno velmi velké tlačítko, vpravo je všechno, co se nastavuje:

| TEST na tabletu | PRINT na tabletu |
|---|---|
| <img src="docs/images/tablet-pick.png" width="400" alt="Hotový test proužků na tabletu"> | <img src="docs/images/tablet-print.png" width="400" alt="PRINT na tabletu na šířku"> |

## Co umí

**Zvětšovák**
- **FOCUS:** světlo pro kompozici a ostření. Zhasne samo po nastavené době a také při odchodu z obrazovky.
- **PRINT:** časy od 0,3 do 900 s, v sekundách nebo v clonách (1, ½, ⅓, ¼, ⅛), s posunem až ±5 clon od základního času.
- **NEW PRINT SIZE:** odhadne nový čas, když změníte velikost fotky nebo clonu. Pro kinofilm a střední formát, papíry v cm i palcích,
  také pro výřez.
- **TEST:** 2 až 10 zkušebních proužků v clonách nebo sekundách, sčítaných nebo samostatných. Aplikace říká, který proužek
  zakrýt.
  - V sekundách se krok může rovnat základnímu času. Každý START pak dá stejnou expozici jako klasické hodiny.
  - MANUAL čeká před každým proužkem na START. AUTO projde všechny samo, s tmavou pauzou 3 až 30 s na posunutí kartonu.
  - Klepnutím na nejlepší proužek přenesete jeho čas do PRINT. Výsledky zůstanou uložené do dalšího testu.
- Volitelně odpočet před expozicí, metronom, pípání a oprava zpoždění relé.

**Vyvolávání**
- **DEV:** hodiny od 0:01 do 60:00 se signálem každou půlminutu a minutu. Jedno klepnutí je spustí, jedno zastaví.
- REPEAT spustí čas znovu pro další fotku. Hodiny běží dál i na ostatních záložkách.

**Bezpečnost**
- Každou expozici ukončuje sama zásuvka. Aby lampa zhasla, nepotřebuje telefon ani Wi-Fi.
- START funguje, až když zásuvka potvrdí, že je lampa zhasnutá. Žádná expozice se sama neopakuje.
- STOP má přednost před vším. Když ho zásuvka nepotvrdí, aplikace posílá vypnutí dál a řekne vám to.
- CHECK PAPER upozorní na expozici, které se nedá věřit.

**Práce ve tmě**
- Vlastní červená klávesnice a hlášení. Aplikace neotevírá světlou klávesnici, oznámení ani okna a nikdy nevibruje.
- Jas od 1 % přímo v aplikaci. Tři rychlá klepnutí na horní řádek ho vrátí na 15 %.
- Tablety mají na šířku vlastní rozložení. Tablet můžete kdykoli otočit, i během expozice.
- ENTER, SPACE a po povolení i tlačítka hlasitosti fungují jako START a STOP.

**Soukromí**
- Aplikace mluví jen s adresami ve vaší místní síti. Nic neshromažďuje.

V plánu: nadržování a dosvěcování (dodge and burn), split-grade.

## Stažení

| Verze | Datum | APK | Změny |
|---|---|---|---|
| **0.6.0-beta** | 2027-01-01 | [RedStop-0.6.0-beta.apk](https://github.com/KU13AR/RedStop/releases/download/v0.6.0-beta/RedStop-0.6.0-beta.apk) | [Co je nového (anglicky)](CHANGELOG.md#060-beta-2027-01-01): NEW PRINT SIZE |
| 0.5.1-beta | 2026-12-31 | [RedStop-0.5.1-beta.apk](https://github.com/KU13AR/RedStop/releases/download/v0.5.1-beta/RedStop-0.5.1-beta.apk) | [Co je nového (anglicky)](CHANGELOG.md#051-beta-2026-12-31), včetně tabletového rozložení z 0.5.0 |
| 0.4.1-beta | 2026-12-31 | [RedStop-0.4.1-beta.apk](https://github.com/KU13AR/RedStop/releases/download/v0.4.1-beta/RedStop-0.4.1-beta.apk) | [Co je nového (anglicky)](CHANGELOG.md#041-beta-2026-12-31) |

Všechny verze jsou v [Releases](https://github.com/KU13AR/RedStop/releases). Jak soubor nainstalovat:
[příručka, kapitola 1](docs/GUIDE.cs.md#instalace-aplikace).

## Co potřebujete

- **Telefon:** Android 8.0 nebo novější, používá se na výšku. Vyzkoušeno na Pixelu 10 Pro s Androidem 17 a v emulátorech
  s Androidem 8, 12 a 15.
- **Nebo tablet:** Android 8.0 nebo novější, na výšku i [na šířku](docs/GUIDE.cs.md#tablety). Vyzkoušeno na Lenovu TB128XU
  s Androidem 13 a v emulátorech s Androidem 8 a 17.
- **Displej:** lepší volba je OLED. LCD, které má většina tabletů, trochu svítí i tam, kde je obraz černý. Viz
  [Displej a světlo](#displej-a-světlo).
- **Zásuvka:** chytrá zásuvka Shelly druhé generace nebo novější, **s relé**. Vyzkoušeno s Shelly Plug M Gen3. Plug S Gen3,
  Outdoor Plug S Gen3, AZ Plug a Plus Plug S by měly fungovat také. Plug PM Gen3 relé nemá a fungovat nebude. Viz
  [všechny modely](docs/GUIDE.cs.md#podporované-zásuvky).
- **Spojení:** jen Wi-Fi, ne Bluetooth. Telefon nebo tablet a zásuvka jsou na stejné Wi-Fi, která nepotřebuje internet, nebo se
  zařízení připojí přímo k Wi-Fi zásuvky, bez routeru. Viz [oba způsoby](docs/GUIDE.cs.md#3-připojení-zásuvky). Aplikace si
  zásuvku pamatuje a může ji používat víc zařízení.

## Displej a světlo

Červený obraz ještě nedělá z displeje bezpečné světlo. Záleží na druhu displeje, jeho velikosti, jasu a vzdálenosti.

| | OLED, AMOLED | LCD, IPS, TFT |
|---|---|---|
| Kde bývá | Mnoho novějších telefonů, některé tablety | Většina tabletů, levnější a starší telefony |
| Černá místa | Zhasnutá, nesvítí | Podsvícení za obrazem trochu prosvítá a je bílé |
| Před použitím | Fog test | Fog test vždy. Když nevyjde, uberte jas, dejte displej dál nebo ho zakryjte červenou fólií pro temnou komoru |

Tablet je navíc několikrát větší než telefon, takže při stejném jasu dává víc světla. Jak svůj displej poznat a vyzkoušet:
[příručka, kapitola 5](docs/GUIDE.cs.md#5-fog-test-je-displej-bezpečný-pro-váš-papír).

## Než otevřete papír

- **Světlé okno při prvním spuštění.** Android jednou ukáže hlášku o zobrazení na celou obrazovku. Poprvé proto aplikaci spusťte
  při normálním světle. Světlé systémové okno se může ukázat i při kopírování textu z aplikace.
- **Červený displej není automaticky bezpečný.** Udělejte
  [fog test](docs/GUIDE.cs.md#5-fog-test-je-displej-bezpečný-pro-váš-papír) s každým papírem, který používáte. Zopakujte ho i po
  aktualizaci z verze starší než 0.2.0, tmavší červené jsou od ní světlejší.
- **Vyzkoušejte zásuvku.** Shelly neslibuje, že každá zásuvka dodrží zlomky sekundy. Projděte
  [kontroly bez papíru](docs/GUIDE.cs.md#4-kontrola-zásuvky-bez-papíru).
- **Po aktualizaci z 0.1.0** si sami zapněte STAY OFF AFTER POWER LOSS. Nové instalace ho mají zapnutý.

## Hlášení problémů

Zkopírujte text ze SETTINGS > DIAGNOSTICS a založte [issue](https://github.com/KU13AR/RedStop/issues), česky nebo anglicky.
Text obsahuje verze, údaje o zařízení a zásuvce a poslední události STOP FAILED, ale žádnou adresu ani název Wi-Fi.

## Vlastní sestavení, licence a knihovny

Postup sestavení a seznam použitých knihoven jsou v [anglickém README](README.md#build-it-yourself).

Vytvořeno pro komunitu lidí z temné komory. Copyright (C) 2026 KU13AR. Program je svobodný software pod licencí GNU GPL verze 3
nebo novější a je BEZ JAKÉKOLI ZÁRUKY. Závazné je anglické znění v souboru [LICENSE](LICENSE).
