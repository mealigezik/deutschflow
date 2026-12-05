// Original, independently authored practice. Dates and links refer to official format sources.
// Mini exercise times are not the duration of a complete official exam.
const source = {
  hrk:'https://www.hrk.de/themen/internationales/internationale-studierende-und-forschende/hochschulzugang-fuer-internationale-studierende/sprachnachweis-deutsch/',
  daad:'https://www.daad.de/en/studying-in-germany/living-in-germany/german-language/',
  dsh:'https://www.hrk.de/fileadmin/redaktion/hrk/02-Dokumente/02-07-Internationales/02-07-22_DSH/20260105_RO-DT_Fassung-HRK-v-04-11-2025-und-KMK-v-27-11-2025.pdf',
  td:'https://www.testdaf.de/de/teilnehmende/der-digitale-testdaf/aufbau-des-digitalen-testdaf/',
  tp:'https://www.testdaf.de/de/teilnehmende/der-papierbasierte-testdaf/aufbau-des-papierbasierten-testdaf/',
  th:'https://www.telc.net/sprachpruefungen/zertifikatspruefung/deutsch/telc-deutsch-c1-hochschule/',
  tb:'https://www.telc.net/sprachpruefungen/zertifikatspruefung/deutsch/telc-deutsch-b2/',
  tc:'https://www.telc.net/sprachpruefungen/zertifikatspruefung/deutsch/telc-deutsch-c1/',
  gb:'https://www.goethe.de/ins/de/de/prf/gzb2.cfm',
  gc:'https://www.goethe.de/ins/de/de/prf/gzc1.cfm',
  gd:'https://www.goethe.de/ins/de/de/prf/gzc2.cfm',
  ob:'https://osd.at/portfolio-item/osd-zertifikat-b2-zb2/',
  oc:'https://osd.at/portfolio-item/osd-zertifikat-c1-zc1/',
  od:'https://osd.at/portfolio-item/osd-zertifikat-c2-zc2/',
  dsd:'https://www.kmk.org/kultusministerkonferenz/uebergreifende-themen/das-deutsche-sprachdiplom-der-kultusministerkonferenz.html',
  fsp:'https://www.tu-braunschweig.de/international-students/application/'
};
export const LEVELS=['B1','B2','C1','C2'];
// format fields: German focus; official published section durations (min) or source-only where variable.
export const GOALS={
  university:{name:'Hochschulzugang / University admission',level:'C1',src:source.hrk,format:'Akademische Sprachkompetenz für Studium und Bewerbung',time:'Studiengangabhängig / programme-specific',pack:'uni'},
  testdaf:{name:'TestDaF (digital)',level:'C1',src:source.td,format:'Lesen · Hören · Schreiben · Sprechen; integrierte akademische Aufgaben',time:'Lesen ~55 | Hören ~40 | Schreiben ~60 | Sprechen ~35 min',pack:'td'},
  'testdaf-paper':{name:'TestDaF (Papier)',level:'C1',src:source.tp,format:'Lese-/Hörverstehen; handschriftliche Textproduktion; mündliche Aufgaben am Computer',time:'Lesen 60 | Hören ~40 | Schreiben 60 | Sprechen ~35 min',pack:'tp'},
  'telc-hs':{name:'telc Deutsch C1 Hochschule',level:'C1',src:source.th,format:'Lesen und Sprachbausteine; Hören; argumentativer Text; Präsentation und Diskussion',time:'Lesen + Sprachbausteine 90 | Hören 40 | Schreiben 70 | Sprechen ~16 min (+20 Vorbereitung)',pack:'th'},
  dsh:{name:'DSH (DSH-2 / DSH-3)',level:'C1',src:source.dsh,format:'Hörtext verarbeiten; Lesetext und wissenschaftssprachliche Strukturen; Textproduktion; mündliche Prüfung',time:'Hören Bearbeitung 10 + 40 (ohne Vortrag) | Lesen + Strukturen 90 | Schreiben 70 min; mündlich nach Hochschulordnung',pack:'dsh'},
  'goethe-b2':{name:'Goethe-Zertifikat B2',level:'B2',src:source.gb,format:'Vier Module; Forumsbeitrag, Nachricht, Diskussion',time:'Lesen 65 | Hören 40 | Schreiben 75 | Sprechen 15 min',pack:'gb'},
  'goethe-c1':{name:'Goethe-Zertifikat C1',level:'C1',src:source.gc,format:'Vier Module; differenzierte Argumentation und Partnergespräch',time:'Modulzeiten: siehe offizieller Anbieter / provider',pack:'gc'},
  'goethe-c2':{name:'Goethe-Zertifikat C2',level:'C2',src:source.gd,format:'Vier Module; komplexe Texte und mündliche Einzelprüfung',time:'Lesen 80 | Hören 35 | Schreiben 80 | Sprechen 15 min',pack:'g2'},
  'telc-b2':{name:'telc Deutsch B2',level:'B2',src:source.tb,format:'Lesen + Sprachbausteine; Hören; halbformelle E-Mail; Gespräch und Planung',time:'Lesen + Sprachbausteine 90 | Hören ~20 | Schreiben 30 | Sprechen ~15 min (+20 Vorbereitung)',pack:'tb'},
  'telc-c1':{name:'telc Deutsch C1',level:'C1',src:source.tc,format:'Lesen + Sprachbausteine; Hören; schriftliche und mündliche Argumentation',time:'Lesen + Sprachbausteine 90 | Hören ~40 | Schreiben 70 | Sprechen ~16 min (+20 Vorbereitung)',pack:'tc'},
  'osd-b2':{name:'ÖSD Zertifikat B2',level:'B2',src:source.ob,format:'Schriftliche und mündliche Module; formelles E-Mail und Meinung',time:'Lesen 90 | Hören ~30 | Schreiben 90 | Sprechen 15–25 min',pack:'ob'},
  'osd-c1':{name:'ÖSD Zertifikat C1',level:'C1',src:source.oc,format:'Schriftliche und mündliche Module; E-Mail, Stellungnahme, Telefonat, Kurzreferat',time:'Lesen 90 | Hören ~40 | Schreiben 90 | Sprechen 15–20 min',pack:'oc'},
  'osd-c2':{name:'ÖSD Zertifikat C2',level:'C2',src:source.od,format:'Vier eigenständige Module; komplexe sprachliche Aufgaben',time:'Modulzeiten: siehe offizieller Anbieter / provider',pack:'o2'},
  dsd:{name:'DSD II (B2/C1)',level:'C1',src:source.dsd,format:'Leseverstehen, Hörverstehen, schriftliche und mündliche Kommunikation; schulisches Programm',time:'Durchführungsbestimmungen der KMK; siehe Quelle',pack:'dsd'},
  fsp:{name:'Studienkolleg / Feststellungsprüfung',level:'B2',src:source.fsp,format:'Aufnahmetest und FSP Deutsch; je nach Studienkolleg und Schwerpunktkurs',time:'Standortabhängig / institution-specific',pack:'fsp'},
  general:{name:'Allgemeines Deutsch / General German',level:'B2',src:source.daad,format:'GER-orientiertes Training, keine bestimmte Prüfung',time:'Eigenes Tempo / self-paced',pack:'uni'}
};
export const MODULES=['lesen','hoeren','schreiben','sprechen','grammatik'];
export const UNIVERSITIES=[
 {id:'hawk',name:'HAWK Hildesheim / Holzminden / Göttingen',scope:'Deutschsprachige Studiengänge; besondere Anforderungen je nach Fach.',requirement:'Regelfall DSH-2 bzw. TestDaF TDN 4; z. B. Gestaltung mit abweichenden Anforderungen (DSH-1 / TDN 3). Studiengang prüfen.',target:'C1',source:'https://open.hawk.de/de/studium/international/internationale-bewerberinnen/zulassung-und-finanzen'},
 {id:'luh',name:'Leibniz Universität Hannover',scope:'Internationale Bewerbungen für Bachelor; Master nach Fachordnung.',requirement:'Bachelor: B1 zur Bewerbung, C1 zur Immatrikulation. Bei C1 z. B. TestDaF 4×4, DSH-2, telc Deutsch C1 Hochschule. Einzelne Master haben andere Voraussetzungen.',target:'C1',source:'https://www.uni-hannover.de/studium/vor-dem-studium/bewerbung-zulassung/voraussetzungen-zum-studium/sprachnachweise'},
 {id:'goe',name:'Universität Göttingen',scope:'Deutschsprachige Studiengänge mit DSH-2-Anforderung; Fachordnung maßgeblich.',requirement:'DSH-2, TestDaF 4×TDN 4 und telc Deutsch C1 Hochschule sind ausgewiesene Nachweismöglichkeiten; Ausnahmen und andere Niveaus beachten.',target:'C1',source:'https://www.uni-goettingen.de/de/113573.html'},
 {id:'tubs',name:'Technische Universität Braunschweig',scope:'Deutschsprachige Studiengänge mit ausländischer Hochschulzugangsberechtigung.',requirement:'Zur Einschreibung u. a. TestDaF 4×4, DSH-2 oder telc Deutsch C1 Hochschule; für Studienkolleg in der Regel B1 zur Bewerbung.',target:'C1',source:'https://www.tu-braunschweig.de/bewerbung/voraussetzungen/auslaendische-hochschulzugangsberechtigung'}
];
export const OFFICIAL={admissions:source.hrk,daad:source.daad,date:'2026-12-05',directory:'https://www.daad.de/en/studying-in-germany/universities/all-degree-programmes/'};
// Pack syntax: thematic text and listening script, two original objective questions each, writing + speaking prompts and models.
// Question: [prompt, correct answer, other option, other option, explanation]. Choice order is shuffled at runtime.
const P={
 uni:[
 'Lernen an der Hochschule',
 'Die Bibliothek hat einen neuen Gruppenraum eröffnet. Er kann online für zwei Stunden reserviert werden. Wer alleine arbeiten möchte, nutzt weiterhin die stillen Arbeitsplätze. Die Hochschule bittet darum, Reservierungen rechtzeitig zu stornieren, damit andere Studierende den Raum nutzen können.',
 ['Wie lange kann man den Gruppenraum reservieren?','Zwei Stunden','Den ganzen Tag','Nur dreißig Minuten','Die Buchung ist auf zwei Stunden begrenzt.'],
 ['Warum soll man eine Reservierung stornieren?','Damit andere den Raum nutzen können.','Weil alle allein lernen müssen.','Weil der Raum geschlossen wird.','So bleiben freie Zeiten verfügbar.'],
 'Guten Morgen. Die Einführung ins wissenschaftliche Arbeiten beginnt am Dienstag um zehn Uhr. Bitte bringen Sie Ihren Laptop mit. Wenn Sie keinen Laptop haben, können Sie vorher im Sekretariat ein Gerät ausleihen. Die Teilnahme ist kostenlos.',
 ['Wann findet die Einführung statt?','Dienstag, zehn Uhr','Montag, zwölf Uhr','Freitag, neun Uhr','Die Uhrzeit wird ausdrücklich genannt.'],
 ['Was kann man im Sekretariat tun?','Einen Laptop ausleihen.','Studiengebühren bezahlen.','Den Kurs absagen.','Das Sekretariat leiht Geräte aus.'],
 'Schreiben Sie eine E-Mail an die Bibliothek. Fragen Sie nach einem Gruppenraum, nennen Sie den gewünschten Termin und bitten Sie um Bestätigung.',
 'Sehr geehrte Damen und Herren, unsere Lerngruppe möchte am Donnerstag von 14 bis 16 Uhr einen Arbeitsraum reservieren. Ist zu dieser Zeit ein Raum verfügbar? Über eine kurze Bestätigung würde ich mich freuen. Mit freundlichen Grüßen',
 'Eine Kommilitonin kann sich nicht gut konzentrieren. Geben Sie ihr zwei konkrete Ratschläge und begründen Sie diese.',
 'Ich würde dir empfehlen, einen ruhigen Arbeitsplatz zu wählen. Außerdem könntest du dein Handy ausschalten, damit du dich besser auf den Text konzentrieren kannst.'
 ],
 td:[
 'Digitale Lehre und Zugang',
 'Eine Hochschule führte ein hybrides Seminar ein. Die Anwesenheitsquote stieg, doch ein Teil der Studierenden nahm seltener aktiv an Diskussionen teil. Die Evaluation zeigt, dass flexible Teilnahme insbesondere Berufstätigen hilft. Die Forschenden warnen jedoch davor, aus Anwesenheitszahlen allein auf Lernerfolg zu schließen.',
 ['Welche Aussage entspricht dem Text?','Mehr Teilnahme bedeutet nicht automatisch mehr Lernerfolg.','Alle Teilnehmenden diskutieren häufiger.','Hybridunterricht schadet Berufstätigen.','Anwesenheit und Lernerfolg sind verschiedene Größen.'],
 ['Welche Funktion hat „jedoch“ im letzten Satz?','Einen Einwand einführen','Einen Zeitpunkt nennen','Ein Beispiel aufzählen','Der Satz relativiert das zuvor genannte positive Ergebnis.'],
 'In unserer Befragung konnten Studierende zwischen Präsenzunterricht, rein digitalen Veranstaltungen und Mischformen wählen. Von hundert Befragten bevorzugten fünfundvierzig die Mischform, dreißig Präsenz und fünfundzwanzig Online-Unterricht. Bei der Interpretation müssen wir beachten, dass nur ein Fachbereich untersucht wurde.',
 ['Welche Form wurde am häufigsten gewählt?','Mischform','Präsenzunterricht','Online-Unterricht','45 von 100 ist der größte Anteil.'],
 ['Welche Einschränkung wird genannt?','Nur ein Fachbereich wurde befragt.','Es wurden keine Studierenden befragt.','Die Anteile ergeben mehr als 100 Prozent.','Die Stichprobe ist fachlich begrenzt.'],
 'Erörtern Sie in einem argumentativen Text die Frage, ob Hochschulen dauerhaft hybride Lehrangebote anbieten sollten. Stellen Sie Vorteile und Nachteile dar und nehmen Sie begründet Stellung.',
 'Hybride Lehre kann den Studienzugang erleichtern, weil berufstätige Studierende zeitlich flexibler sind. Andererseits kann der persönliche Austausch leiden. Entscheidend ist daher, nicht nur Anwesenheit, sondern auch Lernfortschritt zu betrachten. Ich befürworte hybride Angebote, sofern interaktive Formate und technische Unterstützung gewährleistet sind.',
 'Sie diskutieren im Seminar die Befragung: Mischform 45 %, Präsenz 30 %, Online 25 %. Beschreiben Sie die Daten, nennen Sie eine Einschränkung und äußern Sie Ihre Meinung.',
 'Die Mischform ist mit 45 Prozent am beliebtesten. Daraus kann man jedoch nicht auf alle Hochschulen schließen, da nur ein Fachbereich untersucht wurde. Meiner Ansicht nach sollte die Entscheidung von den Lernzielen abhängen.'
 ],
 tp:[
 'Mobilität auf dem Campus',
 'Seit der Einführung eines vergünstigten Semestertickets fahren mehr Studierende mit öffentlichen Verkehrsmitteln. Besonders in den Randgebieten bleiben Verbindungen am Abend lückenhaft. Die Hochschule untersucht deshalb, ob Shuttle-Busse die Erreichbarkeit verbessern würden.',
 ['Was wird untersucht?','Ob Shuttle-Busse die Erreichbarkeit verbessern.','Ob das Semesterticket abgeschafft werden soll.','Ob weniger Studierende pendeln.','Die Untersuchung betrifft mögliche Shuttle-Busse.'],
 ['Wo besteht ein Problem?','In Randgebieten am Abend.','Im Hörsaal am Morgen.','Überall am Wochenende.','Der Text nennt lückenhafte Abendverbindungen.'],
 'Die Befragung zur Campusmobilität zeigt, dass etwa die Hälfte der Studierenden den öffentlichen Verkehr nutzt. Ein Drittel fährt mit dem Fahrrad oder geht zu Fuß. Die übrigen kommen mit dem Auto. Die Entscheidung für ein Verkehrsmittel hängt stark vom Wohnort ab.',
 ['Welche Gruppe ist am größten?','Öffentlicher Verkehr','Fahrrad oder Fußweg','Auto','Etwa die Hälfte nutzt Bus oder Bahn.'],
 ['Welcher Faktor beeinflusst die Entscheidung?','Der Wohnort','Die Prüfungsnote','Das Alter allein','Explizit genannt wird der Wohnort.'],
 'Beschreiben Sie zunächst die fiktiven Anteile (ÖPNV 50 %, Rad/Fuß 33 %, Auto 17 %). Erörtern Sie anschließend, wie die Hochschule nachhaltige Mobilität fördern kann.',
 'Aus den Angaben geht hervor, dass die Hälfte der Befragten öffentliche Verkehrsmittel nutzt. Ein Drittel legt den Weg aktiv zurück. Mehr Busverbindungen und sichere Radwege könnten den Umstieg erleichtern. Allerdings darf die Lage des Wohnorts nicht außer Acht gelassen werden.',
 'Sie beraten einen neuen Studierenden, der außerhalb der Stadt wohnt. Vergleichen Sie Bus, Fahrrad und Auto nach Kosten und Erreichbarkeit.',
 'Der Bus ist häufig günstiger, aber am Abend sind die Verbindungen eingeschränkt. Wenn der Weg sicher ist, eignet sich ein Fahrrad. Für lange Strecken könnte eine Fahrgemeinschaft eine Alternative sein.'
 ],
 th:[
 'Wissenschaftliche Zusammenarbeit',
 'Interdisziplinäre Projekte verbinden unterschiedliche Perspektiven. Ihr Erfolg hängt jedoch davon ab, dass zentrale Begriffe eindeutig definiert werden. In einer Untersuchung berichteten Teams mit gemeinsam vereinbarten Arbeitsregeln seltener über Konflikte. Das Ergebnis belegt einen Zusammenhang, nicht zwingend eine Ursache.',
 ['Was ist eine Voraussetzung erfolgreicher Zusammenarbeit?','Klare gemeinsame Begriffe','Identische Fachrichtungen','Der Verzicht auf Arbeitsregeln','Unterschiedliche Fachsprachen müssen abgestimmt werden.'],
 ['Welche Aussage ist wissenschaftlich angemessen?','Die Daten zeigen einen Zusammenhang.','Die Regeln verursachen immer weniger Konflikte.','Konflikte sind grundsätzlich unmöglich.','Korrelation ist kein Beweis für Kausalität.'],
 'Im Projektseminar teilen wir die Teams morgen ein. Jedes Team legt bis Freitag ein gemeinsames Ziel fest. Die Präsentation soll nicht nur Ergebnisse zeigen, sondern auch die Grenzen der gewählten Methode erklären. Die Rückmeldungen der anderen Teams fließen in die Überarbeitung ein.',
 ['Was ist bis Freitag festzulegen?','Ein gemeinsames Ziel','Die Abschlussnote','Die Raumgröße','Die Zielvereinbarung ist der Termin.'],
 ['Was gehört zur Präsentation?','Auch Grenzen der Methode','Nur positive Ergebnisse','Keine Rückmeldungen','Methodische Grenzen müssen erklärt werden.'],
 'Erörtern Sie, ob interdisziplinäre Gruppenarbeiten verpflichtend sein sollten. Berücksichtigen Sie Nutzen, mögliche Konflikte und Bedingungen erfolgreicher Kooperation.',
 'Interdisziplinäre Gruppenarbeiten fördern den Perspektivwechsel. Allerdings erfordern sie klare Zuständigkeiten und einen hohen Abstimmungsaufwand. Eine Verpflichtung erscheint sinnvoll, sofern Lehrende die Zusammenarbeit durch transparente Regeln unterstützen und individuelle Beiträge nachvollziehbar bleiben.',
 'Halten Sie ein kurzes Referat zur Gruppenarbeit. Formulieren Sie am Ende eine kritische Frage an eine Gesprächspartnerin oder einen Gesprächspartner.',
 'Gruppenarbeit erweitert die fachliche Perspektive, kann aber ungleiche Arbeitsteilung begünstigen. Daher sollten Ziele und Verantwortlichkeiten vorher geklärt werden. Wie ließe sich Ihrer Meinung nach der individuelle Beitrag fair bewerten?'
 ],
 dsh:[
 'Mikroplastik in Gewässern',
 'Mikroplastik entsteht unter anderem, wenn größere Kunststoffteile durch Reibung und Sonneneinstrahlung zerfallen. Die Partikel können von Wasserorganismen aufgenommen werden. Welche Folgen sich daraus für ganze Ökosysteme ergeben, ist Gegenstand weiterer Forschung. Die Verringerung des Eintrags gilt deshalb als eine mögliche Vorsorgemaßnahme.',
 ['Wie kann Mikroplastik entstehen?','Durch den Zerfall größerer Kunststoffteile.','Nur durch das Erhitzen von Wasser.','Ausschließlich in Laboren.','Reibung und Sonne werden als Faktoren genannt.'],
 ['Was ist noch nicht eindeutig geklärt?','Die Auswirkungen auf ganze Ökosysteme.','Ob Kunststoff existiert.','Ob Partikel klein sind.','Die Folgen auf Ökosystemebene werden weiter erforscht.'],
 'Man unterscheidet primäres Mikroplastik, das bereits in kleiner Form entsteht, und sekundäres Mikroplastik, das durch Zerfall größerer Teile gebildet wird. Proben zeigen, dass die Konzentration je nach Ort und Jahreszeit schwankt. Deshalb sind regelmäßige und standardisierte Messungen notwendig.',
 ['Notieren Sie die zwei Arten.','primär und sekundär','flüssig und gasförmig','natürlich und künstlich','Die beiden Begriffe strukturieren den Vortrag.'],
 ['Warum sind regelmäßige Messungen nötig?','Die Konzentration schwankt.','Die Konzentration ist überall gleich.','Messungen sind verboten.','Ort und Jahreszeit beeinflussen die Konzentration.'],
 'Verfassen Sie einen strukturierten Sachtext: Erläutern Sie die Entstehung von Mikroplastik, nennen Sie mögliche Auswirkungen und begründen Sie eine Vorsorgemaßnahme.',
 'Mikroplastik kann sowohl direkt entstehen als auch durch den Zerfall größerer Kunststoffteile gebildet werden. Obwohl nicht alle Folgen abschließend geklärt sind, ist eine Reduzierung des Eintrags sinnvoll. Standardisierte Messungen helfen, Risiken genauer einzuschätzen.',
 'Erklären Sie den Unterschied zwischen primärem und sekundärem Mikroplastik anhand eines Beispiels. Begründen Sie, warum Vorsorge trotz unsicherer Daten sinnvoll ist.',
 'Primäres Mikroplastik liegt bereits als kleines Teilchen vor, sekundäres entsteht durch Zersetzung größerer Teile. Weil Partikel lange in der Umwelt bleiben können, ist eine Verringerung des Eintrags auch bei noch offenen Forschungsfragen sinnvoll.'
 ],
 gb:[
 'Nachhaltig einkaufen',
 'Ein Supermarkt bietet Lebensmittel mit kurzem Mindesthaltbarkeitsdatum günstiger an. Viele Kundinnen und Kunden nutzen das Angebot. Die Filialleitung betont, dass die Produkte vor dem Verkauf kontrolliert werden. Die Initiative soll helfen, weniger Lebensmittel wegzuwerfen.',
 ['Warum sind bestimmte Lebensmittel günstiger?','Das Mindesthaltbarkeitsdatum liegt bald bevor.','Die Produkte sind immer verdorben.','Der Markt schließt dauerhaft.','Ein bald erreichtes Datum ist der Rabattgrund.'],
 ['Welches Ziel verfolgt die Initiative?','Weniger Lebensmittelverschwendung','Mehr Verpackungsmüll','Weniger Kundschaft','Das Wegwerfen soll reduziert werden.'],
 'Am Samstag organisiert unser Stadtteil einen Tauschmarkt. Teilnehmende können bis zu fünf gut erhaltene Kleidungsstücke mitbringen. Die Anmeldung ist nicht nötig. Nicht getauschte Kleidung darf auf Wunsch gespendet werden.',
 ['Was darf man mitbringen?','Bis zu fünf Kleidungsstücke','Nur neue Bücher','Mindestens zehn Geräte','Die Zahl ist höchstens fünf.'],
 ['Muss man sich anmelden?','Nein','Ja, schriftlich','Ja, telefonisch','Es ist keine Anmeldung notwendig.'],
 'Schreiben Sie einen Forumsbeitrag zum Thema nachhaltiger Konsum: Meinung, Gründe, Alternativen und ein konkreter Vorschlag.',
 'Meiner Meinung nach sollten wir bewusster einkaufen. Oft kaufen wir mehr, als wir benötigen. Gebrauchte Produkte sind eine gute Alternative. Außerdem kann man Mahlzeiten planen und Lebensmittel rechtzeitig verwenden.',
 'Diskutieren Sie Vor- und Nachteile eines Tauschmarkts. Geben Sie ein Beispiel aus Ihrem Alltag.',
 'Ein Tauschmarkt spart Geld und schont Ressourcen. Allerdings findet man nicht immer die passende Größe. Ich würde trotzdem teilnehmen, weil ich selten genutzte Kleidung weitergeben kann.'
 ],
 gc:[
 'Künstliche Intelligenz im Studium',
 'KI-Werkzeuge können den Einstieg in komplexe Themen erleichtern, indem sie Begriffe erläutern und Texte strukturieren. Problematisch wird ihr Einsatz, wenn erzeugte Informationen ungeprüft übernommen werden. Hochschulen entwickeln deshalb Regeln, die zwischen unterstützender Nutzung und dem Ersatz eigener wissenschaftlicher Leistung unterscheiden.',
 ['Wo liegt das Problem?','Ungeprüfte Übernahme erzeugter Informationen','Jede Nutzung digitaler Tools','Zu viele Bibliotheken','Die Kritik betrifft fehlende Überprüfung.'],
 ['Welche Unterscheidung ist zentral?','Unterstützung versus Ersatz eigener Leistung','Online versus Papier allein','Zeit versus Geld','Regeln unterscheiden Hilfe und eigenständige Arbeit.'],
 'Im Gespräch erklärte die Dozentin, Studierende dürften KI zur Ideenfindung nutzen, müssten aber Aussagen überprüfen und den Einsatz dokumentieren. Die Bewertung richte sich weiterhin nach der eigenständigen Argumentation.',
 ['Welche Pflicht nennt die Dozentin?','Überprüfen und dokumentieren','KI immer verbieten','Alle Quellen löschen','Die Nutzung muss transparent sein.'],
 ['Was wird weiterhin bewertet?','Eigenständige Argumentation','Anzahl der Prompts','Dauer der Internetnutzung','Bewertet wird die eigene gedankliche Leistung.'],
 'Verfassen Sie eine differenzierte Stellungnahme zum KI-Einsatz im Studium. Erklären Sie Chancen, Risiken und eine praktikable Regelung.',
 'KI kann akademisches Lernen sinnvoll unterstützen, sofern Ergebnisse überprüft werden. Ein pauschales Verbot würde nützliche Lernhilfen ausschließen. Allerdings darf die eigene Argumentationsleistung nicht ersetzt werden. Transparente Kennzeichnung und überprüfbare Quellen sollten daher verbindlich sein.',
 'Präsentieren Sie beide Positionen und reagieren Sie auf den Einwand, ein vollständiges Verbot sei die einzig faire Lösung.',
 'Ein Verbot scheint zunächst gerecht, ist aber schwer durchsetzbar und verhindert sinnvolle Unterstützung. Eine transparent dokumentierte Nutzung mit eigenständiger Bewertung kann gerechter sein.'
 ],
 g2:[
 'Aufmerksamkeit und Öffentlichkeit',
 'Digitale Öffentlichkeit belohnt oft unmittelbar messbare Resonanz. Die Verwechslung von Reichweite mit Relevanz birgt allerdings die Gefahr, dass differenzierte Inhalte an Sichtbarkeit verlieren. Eine funktionierende Debattenkultur setzt daher nicht nur Zugang zu Informationen, sondern auch die Fähigkeit voraus, Widersprüche auszuhalten und Kriterien der Urteilsbildung offenzulegen.',
 ['Welche implizite Kritik enthält der Text?','Messbare Popularität wird vorschnell als Qualität verstanden.','Differenzierte Inhalte sind grundsätzlich nutzlos.','Resonanz ist immer objektiv.','Reichweite und Relevanz werden problematisch gleichgesetzt.'],
 ['Welche Fähigkeit wird gefordert?','Widersprüche aushalten und Urteile begründen','Nur Mehrheitsmeinungen wiedergeben','Jede Diskussion vermeiden','Die Qualität einer Debatte hängt auch von Reflexion ab.'],
 'Der Medienforscher unterscheidet zwischen kurzfristiger Aufmerksamkeit und langfristigem Vertrauen. Während zugespitzte Überschriften oft schnell Klicks erzeugen, setzt Vertrauen nachvollziehbare Belege und die Bereitschaft voraus, Irrtümer zu korrigieren. Seine These lautet nicht, dass Aufmerksamkeit wertlos sei, sondern dass sie allein kein tragfähiges Qualitätsmaß bildet.',
 ['Welche Aussage trifft zu?','Aufmerksamkeit ist kein ausreichendes Qualitätsmaß.','Klicks erzeugen zwingend Vertrauen.','Korrekturen schaden immer der Glaubwürdigkeit.','Die These relativiert den Wert bloßer Reichweite.'],
 ['Was fördert Vertrauen?','Belege und Korrekturbereitschaft','Nur Zuspitzung','Verzicht auf Quellen','Genannt sind nachvollziehbare Belege und Fehlerkorrektur.'],
 'Schreiben Sie einen analytischen Kommentar: Inwiefern beeinflusst die Ökonomie der Aufmerksamkeit die Qualität öffentlicher Debatten? Differenzieren Sie zwischen Sichtbarkeit, Relevanz und Vertrauen.',
 'Reichweite ist eine notwendige Voraussetzung, aber kein hinreichender Maßstab öffentlicher Relevanz. Wenn unmittelbare Resonanz zum alleinigen Ziel wird, geraten sorgfältige Argumente unter Druck. Eine verantwortungsvolle Öffentlichkeit müsste daher Transparenz und Korrekturbereitschaft ebenso honorieren wie Zugänglichkeit.',
 'Verteidigen Sie eine differenzierte These zur digitalen Öffentlichkeit. Gehen Sie auf das Gegenargument ein, populäre Formate demokratisierten den Zugang.',
 'Populäre Formate können zweifellos Zugangsbarrieren senken. Daraus folgt jedoch nicht, dass möglichst hohe Reichweite ein Qualitätsbeweis ist. Demokratisierung und sorgfältige Urteilsbildung sollten sich vielmehr ergänzen.'
 ],
 tb:[
 'Sprachkurs und Terminplanung',
 'Ein Bildungszentrum bietet einen Abendkurs mit zwei Terminen pro Woche an. Wer an einem Termin nicht teilnehmen kann, hat Zugriff auf schriftliche Materialien. Eine persönliche Nachholstunde ist nur bei rechtzeitiger Abmeldung möglich.',
 ['Wie oft findet der Kurs statt?','Zweimal pro Woche','Jeden Morgen','Einmal monatlich','Es gibt zwei Termine pro Woche.'],
 ['Wann ist eine Nachholstunde möglich?','Bei rechtzeitiger Abmeldung','Immer automatisch','Nur im nächsten Jahr','Die Bedingung ist rechtzeitige Abmeldung.'],
 'Die Kursleitung informiert: Der Raum für heute hat sich geändert. Treffen Sie sich bitte um achtzehn Uhr in Raum 204. Die Unterrichtszeit bleibt gleich; nur der Raum ist neu.',
 ['Was wurde geändert?','Der Raum','Die Lehrkraft','Die Unterrichtszeit','Nur Raum 204 ist neu.'],
 ['Um wie viel Uhr beginnt der Kurs?','18 Uhr','20 Uhr','16 Uhr','Die Kurszeit bleibt 18 Uhr.'],
 'Sie können am Kursabend nicht teilnehmen. Schreiben Sie eine halbformelle E-Mail an die Kursleitung, erklären Sie die Situation und bitten Sie um einen Ersatztermin.',
 'Guten Tag Frau Müller, leider kann ich am Donnerstag wegen eines Termins nicht am Unterricht teilnehmen. Wäre es möglich, die Stunde nachzuholen? Ich melde mich rechtzeitig ab und danke Ihnen für Ihre Rückmeldung. Freundliche Grüße',
 'Planen Sie mit einer Lernpartnerin eine gemeinsame Prüfungsvorbereitung. Vereinbaren Sie Zeitpunkt, Ort und Aufgaben.',
 'Wir könnten uns am Samstag in der Bibliothek treffen. Ich bereite die Grammatik vor und du suchst einen Lesetext. Passt dir zehn Uhr?'
 ],
 tc:[
 'Vertrauensarbeitszeit',
 'Flexible Arbeitszeitmodelle ermöglichen Beschäftigten mehr Entscheidungsspielraum. Zugleich können sie dazu führen, dass Arbeitszeit und Freizeit weniger klar getrennt sind. Als wirksam gilt daher nicht Freiheit ohne Grenzen, sondern die Kombination aus Autonomie, erreichbaren Zielen und transparenten Vereinbarungen.',
 ['Was ist die zentrale These?','Autonomie braucht klare Vereinbarungen.','Flexible Arbeit ist immer schlecht.','Arbeitszeit darf nie flexibel sein.','Die Kombination von Spielraum und Regeln wird empfohlen.'],
 ['Welches Risiko wird genannt?','Unklare Trennung von Arbeit und Freizeit','Zu wenige digitale Geräte','Keine Entscheidungen am Arbeitsplatz','Die Grenzen zwischen Beruf und Freizeit verschwimmen.'],
 'Die Personalabteilung berichtet von einem Pilotprojekt. Beschäftigte durften ihre Arbeitszeit frei einteilen, mussten aber gemeinsame Erreichbarkeitszeiten einhalten. In einer Befragung stieg die Zufriedenheit; die Ergebnisse zur Produktivität waren hingegen unterschiedlich.',
 ['Welche Regel galt im Pilotprojekt?','Gemeinsame Erreichbarkeitszeiten','Keine Kontakte mit Kollegen','Ausschließlich Nachtarbeit','Die Erreichbarkeit war vereinbart.'],
 ['Was lässt sich zur Produktivität sagen?','Die Ergebnisse waren uneinheitlich.','Sie stieg bei allen.','Sie wurde nicht erwähnt.','Es gab unterschiedliche Ergebnisse.'],
 'Erörtern Sie flexible Arbeitszeit aus Sicht von Beschäftigten und Organisationen und entwickeln Sie eine konkrete Maßnahme.',
 'Flexible Arbeit kann die Vereinbarkeit von Beruf und Privatleben verbessern. Ohne klare Grenzen besteht allerdings die Gefahr ständiger Erreichbarkeit. Verbindliche Ruhezeiten und gemeinsame Zeitfenster bieten einen Ausgleich.',
 'Halten Sie eine kurze Präsentation über flexible Arbeitsmodelle und formulieren Sie eine Frage zur anschließenden Diskussion.',
 'Flexible Modelle setzen Vertrauen und Zielklarheit voraus. Ich halte feste Kommunikationszeiten für sinnvoll. Wie könnten Unternehmen sicherstellen, dass Beschäftigte die vereinbarte Freizeit tatsächlich nutzen?'
 ],
 ob:[
 'Reparatur statt Neukauf',
 'Eine Werkstatt in Graz bietet monatlich einen Reparaturtreff an. Freiwillige helfen bei kleinen technischen Problemen. Ersatzteile müssen Teilnehmende selbst mitbringen. Die Initiative möchte Ressourcen sparen und praktische Fähigkeiten vermitteln.',
 ['Was bieten Freiwillige an?','Hilfe bei Reparaturen','Kostenlose Neugeräte','Verkauf von Möbeln','Sie unterstützen bei kleinen Problemen.'],
 ['Wer bringt Ersatzteile mit?','Die Teilnehmenden','Immer die Stadt','Niemand','Teile sind selbst mitzubringen.'],
 'In der Stadtbibliothek Salzburg beginnt nächste Woche eine Ausstellung über Wiederverwendung. Der Eintritt ist frei. Für die Führung am Freitag ist eine Anmeldung erforderlich, weil die Gruppe auf zwanzig Personen begrenzt ist.',
 ['Was kostet der Eintritt?','Nichts','Zwanzig Euro','Fünf Euro','Der Eintritt ist frei.'],
 ['Warum muss man sich für die Führung anmelden?','Die Gruppengröße ist begrenzt.','Die Ausstellung ist geschlossen.','Die Führung findet online statt.','Es gibt höchstens zwanzig Plätze.'],
 'Verfassen Sie ein formelles E-Mail an eine Reparaturinitiative. Beschreiben Sie ein Gerät, fragen Sie nach Hilfe und erkundigen Sie sich nach Kosten.',
 'Sehr geehrte Damen und Herren, mein Wasserkocher funktioniert nicht mehr. Ich möchte ihn reparieren lassen, statt ein neues Gerät zu kaufen. Können Sie mir sagen, ob Sie bei diesem Problem helfen und welche Kosten entstehen könnten?',
 'Beschreiben Sie die Szene eines Reparaturtreffs: Werkzeug, defektes Gerät, zwei Personen. Erläutern Sie Vorteile und Grenzen.',
 'Zwei Personen untersuchen gemeinsam ein defektes Gerät. Die Reparatur spart Ressourcen, erfordert aber manchmal Fachwissen und Ersatzteile.'
 ],
 oc:[
 'Wohnen und Stadtentwicklung',
 'In vielen Städten steigen die Wohnkosten, während Flächen für Neubauten begrenzt sind. Eine Strategie ist die Umnutzung ehemaliger Bürogebäude. Sie kann Wohnraum schaffen, setzt jedoch bauliche Anpassungen und eine geeignete Infrastruktur voraus. Die Kosten müssen projektbezogen geprüft werden.',
 ['Welche Voraussetzung wird genannt?','Bauliche Anpassungen und Infrastruktur','Der Abriss aller Gebäude','Der Verzicht auf Planung','Die Umnutzung stellt technische Anforderungen.'],
 ['Was folgt aus dem Text für Kosten?','Sie müssen im Einzelfall geprüft werden.','Sie sind immer niedrig.','Sie spielen keine Rolle.','Es gibt keine pauschale Kostenbewertung.'],
 'Die Wohnbauexpertin erklärt: Eine Umnutzung kann schneller sein als ein Neubau, wenn die Gebäudestruktur geeignet ist. Allerdings müssen Brandschutz, Belichtung und Zugänglichkeit berücksichtigt werden. Ein positiver Effekt ist möglich, aber nicht garantiert.',
 ['Welche Bedingung ermöglicht schnellere Umnutzung?','Eine geeignete Gebäudestruktur','Der Verzicht auf Brandschutz','Keine Nachfrage','Die Struktur muss passen.'],
 ['Welche Anforderungen nennt sie?','Brandschutz, Belichtung, Zugänglichkeit','Nur Fassadenfarbe','Nur Möbel','Alle drei baulichen Aspekte sind relevant.'],
 'Schreiben Sie einen Kommentar zur Umnutzung leerstehender Bürogebäude. Nennen Sie Voraussetzungen, Chancen und einen Einwand.',
 'Die Umnutzung kann knappen Wohnraum schaffen und bestehende Ressourcen nutzen. Sie sollte jedoch nicht pauschal als kostengünstig gelten. Besonders Brandschutz und Tageslicht können umfangreiche Anpassungen notwendig machen. Eine sorgfältige Machbarkeitsprüfung erscheint daher unverzichtbar.',
 'Sie telefonieren mit einer städtischen Beratungsstelle. Formulieren Sie Ihr Anliegen, fragen Sie nach Voraussetzungen und fassen Sie die nächsten Schritte zusammen.',
 'Guten Tag, ich erkundige mich nach Möglichkeiten, ein leerstehendes Gebäude umzunutzen. Welche baulichen Nachweise wären erforderlich? Ich würde zunächst die Machbarkeit prüfen lassen und anschließend einen Beratungstermin vereinbaren.'
 ],
 o2:[
 'Verantwortung technischer Systeme',
 'Automatisierte Entscheidungssysteme können Verfahren beschleunigen, doch ihre Ergebnisse hängen von den verwendeten Daten und Annahmen ab. Eine formal konsistente Entscheidung ist nicht notwendigerweise gesellschaftlich angemessen. Verantwortliche Organisationen müssen deshalb die Grenzen der Automatisierung erkennen und nachvollziehbare Überprüfungsverfahren etablieren.',
 ['Welche Differenzierung ist zentral?','Formale Konsistenz ist nicht gleich gesellschaftliche Angemessenheit.','Schnelle Entscheidungen sind immer fair.','Daten haben keinen Einfluss.','Der Text trennt technische und normative Kriterien.'],
 ['Welche Maßnahme wird gefordert?','Nachvollziehbare Überprüfung','Vollständiger Verzicht auf Entscheidungen','Geheimhaltung der Annahmen','Überprüfung soll Verantwortung ermöglichen.'],
 'Die Expertin weist darauf hin, dass menschliche Kontrolle allein keine ausreichende Garantie darstellt, wenn die kontrollierende Person die Entscheidungskriterien nicht nachvollziehen kann. Entscheidend sind verständliche Informationen und wirksame Möglichkeiten, fehlerhafte Ergebnisse anzufechten.',
 ['Warum genügt bloße Kontrolle nicht?','Die Kriterien müssen nachvollziehbar sein.','Menschen machen keine Fehler.','Automatisierung ist grundsätzlich verboten.','Kontrolle setzt Verständnis voraus.'],
 ['Was ist zusätzlich erforderlich?','Möglichkeiten zur Anfechtung fehlerhafter Ergebnisse','Nur höhere Geschwindigkeit','Unveränderliche Entscheidungen','Wirksame Korrekturmechanismen sind nötig.'],
 'Verfassen Sie einen fachsprachlich präzisen Kommentar über die Grenzen automatisierter Entscheidungen. Unterscheiden Sie Effizienz, Nachvollziehbarkeit und Verantwortlichkeit.',
 'Effizienz ist ein wichtiges, aber kein hinreichendes Entscheidungskriterium. Wo automatisierte Verfahren erhebliche Folgen haben, müssen Annahmen überprüfbar und Fehler korrigierbar sein. Verantwortlichkeit lässt sich nicht durch formale Konsistenz ersetzen.',
 'Präsentieren Sie eine differenzierte Position zu automatisierten Entscheidungen; reagieren Sie auf den Einwand, menschliche Entscheidungen seien ebenfalls fehleranfällig.',
 'Der Einwand ist berechtigt: Auch Menschen urteilen nicht fehlerfrei. Gerade deshalb sollte die Entscheidung nicht unkontrolliert delegiert werden. Transparenz und die Möglichkeit wirksamer Korrektur sind für beide Entscheidungsformen entscheidend.'
 ],
 dsd:[
 'Schule und ehrenamtliches Engagement',
 'Eine Schule hat ein freiwilliges Engagementprojekt eingeführt. Schülerinnen und Schüler unterstützen soziale Einrichtungen oder Umweltinitiativen. Die Schule stellt Zeit für die Reflexion zur Verfügung. Einige Jugendliche wünschen sich jedoch mehr Wahlmöglichkeiten bei der Projektauswahl.',
 ['Was bietet die Schule zusätzlich an?','Zeit zur Reflexion','Geld für alle','Eine Pflichtprüfung','Die Schule ermöglicht Reflexion.'],
 ['Welcher Wunsch wird genannt?','Mehr Wahlmöglichkeiten','Weniger Verantwortung','Kein Unterricht','Die Jugendlichen möchten selbst stärker auswählen.'],
 'Bei der Präsentation unseres Projekts erzählten zwei Schülerinnen, dass sie durch die Arbeit in einem Seniorenheim gelernt hätten, Gespräche besser zu führen. Andere Teilnehmende halfen in einem Umweltprojekt. Alle Gruppen sollten ihre Erfahrungen anschließend vorstellen.',
 ['Was lernten die Schülerinnen?','Gespräche besser führen','Autos reparieren','Schneller rechnen','Die Erfahrung betraf Kommunikation.'],
 ['Was sollten alle Gruppen tun?','Erfahrungen vorstellen','Eine schriftliche Prüfung ablegen','Die Projekte beenden','Die Präsentation schließt das Projekt ab.'],
 'Schreiben Sie einen zusammenhängenden Text: Geben Sie die Textaussagen wieder, beschreiben Sie mögliche Erfahrungen und nehmen Sie begründet Stellung zur Frage, ob Schulen Engagement fördern sollen.',
 'Das Projekt verbindet freiwilliges Engagement mit Reflexion. Meiner Ansicht nach ist es sinnvoll, weil Jugendliche Verantwortung übernehmen und neue Perspektiven kennenlernen. Gleichzeitig sollte die Auswahl frei bleiben, damit Motivation und persönliche Interessen berücksichtigt werden.',
 'Präsentieren Sie ein Thema aus Schule oder Alltag, nennen Sie zwei Aspekte, begründen Sie Ihre Position und beantworten Sie eine mögliche Rückfrage.',
 'Ehrenamtliches Engagement kann soziale Kompetenzen stärken. Ein Zwang wäre jedoch problematisch, weil Freiwilligkeit wichtig ist. Schulen sollten deshalb vielfältige Möglichkeiten anbieten.'
 ],
 fsp:[
 'Studienkolleg und Fachsprache',
 'Ein Studienkolleg bereitet internationale Studienbewerbende auf das Studium vor. Je nach Schwerpunktkurs stehen unterschiedliche Fächer im Mittelpunkt. Im Deutschunterricht werden unter anderem Sachtexte gelesen und Fachbegriffe erklärt. Die Anforderungen unterscheiden sich je nach Standort.',
 ['Wovon hängen die Fächer ab?','Vom Schwerpunktkurs','Nur vom Wohnort','Vom Alter der Lehrkraft','T-, M- oder andere Kurse haben unterschiedliche Schwerpunkte.'],
 ['Was gilt für die Anforderungen?','Sie unterscheiden sich je nach Standort.','Sie sind weltweit identisch.','Es gibt nie Prüfungen.','Die Regeln hängen vom Studienkolleg ab.'],
 'Bitte beachten Sie folgende Informationen zur Einführung: Die Teilnehmenden des technischen Kurses treffen sich am Montag im Labor. Für den Wirtschaftskurs beginnt die Einführung in Raum drei. Bringen Sie Ihre Unterlagen und einen Taschenrechner mit.',
 ['Wo trifft sich der technische Kurs?','Im Labor','In Raum drei','In der Mensa','Das Labor ist dem technischen Kurs zugeordnet.'],
 ['Was soll man mitbringen?','Unterlagen und Taschenrechner','Nur einen Stift','Keine Materialien','Beide Gegenstände werden genannt.'],
 'Beschreiben Sie in einem Sachtext Ihr geplantes Studienfach. Erklären Sie, welche fachsprachlichen Fähigkeiten Sie im Studienkolleg erwerben möchten.',
 'Ich interessiere mich für Informatik. Dafür möchte ich technische Texte verstehen und mathematische Zusammenhänge erklären können. Im Studienkolleg will ich besonders wissenschaftliche Fachbegriffe und die strukturierte Darstellung von Ergebnissen üben.',
 'Erklären Sie einem neuen Teilnehmenden, wie man sich auf einen fachsprachlichen Sachtext vorbereitet. Geben Sie zwei Beispiele.',
 'Zuerst sollte man die Überschrift lesen und zentrale Begriffe markieren. Danach kann man unbekannte Fachwörter aus dem Zusammenhang erschließen und den Inhalt in eigenen Worten zusammenfassen.'
 ]
};
const grammar={
 B1:[
 ['Ich lerne Deutsch, ___ ich in Deutschland studieren möchte.','weil','obwohl','trotzdem','Nach „weil“ steht das finite Verb im Nebensatz am Ende.'],
 ['Morgen ___ wir einen Termin vereinbaren.','müssen','muss','müsst','Subjekt „wir“ verlangt „müssen“.'],
 ['Ich interessiere mich ___ Informatik.','für','an','mit','sich interessieren für + Akkusativ.'],
 ['Der Kurs beginnt ___ Montag.','am','im','um','Wochentage: am Montag.']
 ],
 B2:[
 ['___ die Aufgabe schwierig war, hat sie sie gelöst.','Obwohl','Deshalb','Wegen','„Obwohl“ leitet einen konzessiven Nebensatz ein.'],
 ['Der Antrag muss bis Freitag ___ werden.','eingereicht','einreichen','einreichte','Passiv mit Modalverb: Partizip II + werden.'],
 ['Die Zahl der Studierenden ist ___ 20 Prozent gestiegen.','um','auf','mit','„um“ bezeichnet die Differenz; „auf“ den neuen Wert.'],
 ['Er verfügt ___ umfangreiche Erfahrung.','über','mit','an','verfügen über + Akkusativ.']
 ],
 C1:[
 ['___ steigender Kosten wurde das Projekt fortgeführt.','Trotz','Obwohl','Dennoch','„Trotz“ regiert hier den Genitiv.'],
 ['Die Ergebnisse lassen ___ aus den Daten ableiten.','sich','sie','ihnen','„sich lassen + Infinitiv“ ist eine Passiversatzform.'],
 ['Die Studie kommt ___ dem Ergebnis, dass die Maßnahme wirkt.','zu','auf','an','zu dem Ergebnis kommen.'],
 ['Je sorgfältiger man prüft, ___ zuverlässiger wird das Ergebnis.','desto','trotzdem','obwohl','Korrelative Verbindung: je … desto.']
 ],
 C2:[
 ['Die Annahme, ___ die Studie beruht, ist umstritten.','auf der','auf die','an dem','beruhen auf + Dativ; Relativpronomen „der“.'],
 ['Die Befunde sind mit Vorsicht zu ___, zumal die Stichprobe klein ist.','interpretieren','interpretiert','interpretierend','„sein + zu + Infinitiv“ drückt hier Notwendigkeit aus.'],
 ['Nicht zuletzt ___ die Datenlage eine differenzierte Betrachtung.','erfordert','erfordern','erforderte es','Subjekt „die Datenlage“ ist Singular.'],
 ['Die These ist plausibel, ___ sie keineswegs abschließend belegt ist.','wenngleich','infolgedessen','demzufolge','„wenngleich“ drückt einen Einwand aus.']
 ]
};
// Leveled independent text packs. Exam-specific packs remain fixed to the target level.
const L={
 B1:['Im Hochschulalltag','Mia besucht einen Deutschkurs. Sie lernt jeden Morgen eine halbe Stunde. Am Wochenende übt sie mit einer Freundin.','Wann lernt Mia?','Jeden Morgen','Nur am Wochenende','Nie','Die Zeit steht im ersten Abschnitt.','Am Freitag fällt der Kurs aus. Die nächste Stunde findet am Montag statt.','Wann findet die nächste Stunde statt?','Montag','Freitag','Sonntag','Der Freitagstermin fällt aus.','Schreiben Sie eine kurze Nachricht: Sie können morgen nicht zum Kurs kommen.','Hallo, leider kann ich morgen nicht zum Kurs kommen. Kannst du mir bitte die Aufgaben schicken?','Stellen Sie sich vor. Beschreiben Sie Ihr Lernziel.','Ich lerne Deutsch, weil ich in Deutschland studieren möchte.'],
 B2:['Lernstrategien','Studierende profitieren häufig von regelmäßigen Wiederholungen und aktivem Abrufen. Wer nur liest, überschätzt manchmal sein Wissen. Kurze Selbsttests zeigen dagegen, welche Inhalte noch geübt werden müssen.','Was zeigen Selbsttests?','Welche Inhalte noch geübt werden müssen.','Dass man nichts mehr lernen muss.','Wie alt Studierende sind.','Ein Test macht Lernlücken sichtbar.','Wir empfehlen, den Lernstoff in kleinen Einheiten zu bearbeiten. Wiederholen Sie erst nach einer Pause, statt alles an einem Abend zu lernen.','Was wird empfohlen?','Kleine Einheiten und Pausen','Alles an einem Abend','Keine Wiederholung','Regelmäßige Einheiten sind das Ziel.','Erörtern Sie zwei Vor- und Nachteile von Lerngruppen.','Lerngruppen ermöglichen gegenseitige Unterstützung. Allerdings kann es schwierig sein, gemeinsame Termine zu finden.','Geben Sie Tipps zur Vorbereitung einer Prüfung.','Ich würde einen Lernplan erstellen und regelmäßig Selbsttests machen.'],
 C1:['Forschung und Erkenntnis','Wissenschaftliche Forschung unterscheidet zwischen Beobachtung und Erklärung. Eine Studie kann einen Zusammenhang zeigen, ohne dessen Ursache eindeutig zu bestimmen. Deshalb sind methodische Transparenz und Replizierbarkeit wichtig.','Welche Unterscheidung ist wichtig?','Zusammenhang und Ursache','Lesen und Schreiben','Zeit und Ort','Ein beobachteter Zusammenhang beweist keine Ursache.','Die Forscherin betont, dass Ergebnisse nur unter bestimmten Bedingungen gelten. Weitere Studien müssten prüfen, ob sie auch auf andere Gruppen übertragbar sind.','Was muss weiter geprüft werden?','Übertragbarkeit auf andere Gruppen','Die Rechtschreibung','Die Uhrzeit','Die Gültigkeit für andere Gruppen ist offen.','Erörtern Sie, weshalb methodische Transparenz in der Forschung notwendig ist.','Methodische Transparenz ermöglicht es, Ergebnisse kritisch zu prüfen. Sie verbessert die Nachvollziehbarkeit, garantiert jedoch nicht automatisch Replizierbarkeit.','Erklären Sie im Seminar den Unterschied zwischen Korrelation und Kausalität.','Eine Korrelation zeigt einen statistischen Zusammenhang. Für Kausalität muss zusätzlich geprüft werden, ob ein Faktor tatsächlich den anderen beeinflusst.'],
 C2:['Wissen und Ungewissheit','Die Forderung nach eindeutigen Antworten steht bisweilen im Widerspruch zur vorläufigen Natur wissenschaftlicher Erkenntnis. Unsicherheit ist nicht notwendigerweise ein Defizit, sondern kann Ausdruck sorgfältiger Abwägung sein. Eine öffentliche Debatte muss deshalb zwischen gesichertem Wissen und plausiblen Hypothesen unterscheiden.','Welche Sicht auf Unsicherheit wird vertreten?','Sie kann Ausdruck sorgfältiger Abwägung sein.','Sie beweist Unfähigkeit.','Sie ist stets belanglos.','Der Text bewertet begründete Unsicherheit differenziert.','Der Wissenschaftstheoretiker warnt davor, vorläufige Befunde entweder als endgültige Wahrheiten zu behandeln oder wegen ihrer Vorläufigkeit vollständig abzulehnen. Er plädiert für abgestufte Urteile.','Wofür plädiert der Sprecher?','Abgestufte Urteile','Absolute Gewissheit in jeder Frage','Ablehnung aller Forschung','Urteile sollen der Stärke der Evidenz entsprechen.','Analysieren Sie das Spannungsverhältnis zwischen verständlicher Wissenschaftskommunikation und der angemessenen Darstellung von Ungewissheit.','Eine klare Darstellung erleichtert den Zugang, darf jedoch die Grenzen einer Aussage nicht verschleiern. Verständlichkeit und methodische Redlichkeit ergänzen einander, wenn Unsicherheit konkret erläutert wird.','Vertreten Sie eine differenzierte Position zur öffentlichen Darstellung wissenschaftlicher Unsicherheit.','Vorschnelle Gewissheit kann Vertrauen untergraben. Umgekehrt sollte begründete Unsicherheit nicht als Beliebigkeit erscheinen; entscheidend ist die transparente Gewichtung der Evidenz.']
};
function q(row){return {prompt:row[0],choices:row.slice(1,4),answer:row[1],feedback:row[4]}}
function leveled(level){const v=L[level];return [v[0],v[1],v.slice(2,7),null,v[7],v.slice(8,13),null,v[13],v[14],v[15],v[16]]}
export function trainingLevel(profile,exam){return exam&&GOALS[profile.goal]?.level?GOALS[profile.goal].level:profile.level}
export function makeExercise(profile,module,exam=false,iteration=0){
 const goal=GOALS[profile.goal]||GOALS.general, level=trainingLevel(profile,exam), pack=exam?P[goal.pack]:leveled(level), title=pack[0]; const id=(exam?profile.goal:level)+':'+module+':'+(module==='grammatik'?iteration%2:0);
 const core={id,title,module,level,goal:exam?profile.goal:'general',exam,format:exam?goal.format:'GER-orientiertes Training',minutes:({'lesen':5,'hoeren':4,'schreiben':10,'sprechen':3,'grammatik':4})[module]};
 if(module==='lesen'||module==='hoeren'){const read=module==='lesen',base=read?1:4,questions=[pack[base+1],pack[base+2]].filter(Boolean).map(q);
 if(exam&&['dsh','testdaf','testdaf-paper','fsp','osd-c2'].includes(profile.goal)&&(!read||profile.goal==='dsh')){const item=questions[0];item.type='short';item.prompt+=' (Stichworte / kurze Antwort)';item.accept=[item.answer.replace(/[.!?]+$/,'')];}
 else if(exam&&['telc-hs','telc-b2','telc-c1','dsd','goethe-b2','osd-b2'].includes(profile.goal)){const item=questions[0];const falseStatement=iteration%2===1;const statement=falseStatement?item.choices[1]:item.answer;item.prompt=item.prompt+' — Aussage: '+statement;item.choices=['Richtig','Falsch'];item.answer=falseStatement?'Falsch':'Richtig';}
 return {...core,passage:pack[base],questions,kind:'objective',instruction:read?'Lesen Sie den Text und beantworten Sie die Fragen.':'Hören Sie den Text und beantworten Sie die Fragen. Es handelt sich um eine synthetische Übungsstimme.'}}
 if(module==='grammatik'){const arr=grammar[level];return {...core,kind:'objective',title:'Sprachbausteine · '+level,questions:arr.slice((iteration%2)*2,(iteration%2)*2+2).map(q),instruction:'Wählen Sie die passende Form.'}}
 const writing=module==='schreiben';return {...core,kind:'self',instruction:pack[writing?7:9],model:pack[writing?8:10],rubric:writing?['Aufgabe vollständig erfüllt','Klarer Aufbau und Zusammenhang','Passender Wortschatz / Kollokationen','Grammatik und Ausdruck überprüft']:['Aufgabe vollständig beantwortet','Gedanken logisch aufgebaut','Wortschatz passend und verständlich','Deutlich und zusammenhängend gesprochen']};
}
export function trainingSummary(attempts,level,goal){
 const relevant=attempts.filter(x=>x.level===level&&(x.goal===goal||x.goal==='general'));
 return MODULES.map(module=>{const all=relevant.filter(x=>x.module===module),obj=all.filter(x=>x.evidence==='objective'),self=all.filter(x=>x.evidence==='self');return {module,attempts:all.length,correct:obj.reduce((a,x)=>a+x.correct,0),total:obj.reduce((a,x)=>a+x.total,0),selfCorrect:self.reduce((a,x)=>a+x.correct,0),selfTotal:self.reduce((a,x)=>a+x.total,0)}})
}
