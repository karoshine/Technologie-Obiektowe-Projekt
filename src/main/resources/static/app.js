const ENUMY = {
    typStoiska: ['POWIERZCHNIA_POD_WLASNA_ZABUDOWE', 'STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA'],
    strefa: ['PAWILON_CENTRALNY', 'PAWILON_BOCZNY', 'TEREN_ZEWNETRZNY'],
    rodzajUslugi: ['ZABUDOWA'],
    statusNaleznosci: ['NIEOPLACONA', 'OPLACONA']
};

const formatKwoty = (v) => (v === null || v === undefined ? '' : Number(v).toLocaleString('pl-PL', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
}));
const formatLiczby = (v) => (v === null || v === undefined ? '' : Number(v).toLocaleString('pl-PL', {
    maximumFractionDigits: 2
}));
const wartoscSciezki = (obiekt, sciezka) => sciezka.split('.').reduce((o, k) => (o == null ? undefined : o[k]), obiekt);
const ustawSciezke = (obiekt, sciezka, wartosc) => {
    const czesci = sciezka.split('.');
    let cel = obiekt;
    for (const czesc of czesci.slice(0, -1)) {
        cel[czesc] = cel[czesc] ?? {};
        cel = cel[czesc];
    }
    cel[czesci[czesci.length - 1]] = wartosc;
};

const el = (tag, atrybuty = {}, ...dzieci) => {
    const wezel = document.createElement(tag);
    for (const [klucz, wartosc] of Object.entries(atrybuty)) {
        if (klucz === 'class') {
            wezel.className = wartosc;
        } else if (klucz.startsWith('on')) {
            wezel.addEventListener(klucz.slice(2), wartosc);
        } else if (wartosc !== false && wartosc !== null && wartosc !== undefined) {
            wezel.setAttribute(klucz, wartosc === true ? '' : wartosc);
        }
    }
    for (const dziecko of dzieci.flat()) {
        if (dziecko === null || dziecko === undefined || dziecko === false) {
            continue;
        }
        wezel.append(dziecko instanceof Node ? dziecko : String(dziecko));
    }
    return wezel;
};

const zastap = (kontener, ...dzieci) => kontener.replaceChildren(
    ...dzieci.flat().filter((dziecko) => dziecko !== null && dziecko !== undefined && dziecko !== false)
);

class BladApi extends Error {
    constructor(status, komunikat, szczegoly) {
        super(komunikat);
        this.status = status;
        this.szczegoly = szczegoly;
    }
}

async function api(metoda, sciezka, cialo) {
    const odpowiedz = await fetch(sciezka, {
        method: metoda,
        headers: cialo === undefined ? {} : {'Content-Type': 'application/json'},
        body: cialo === undefined ? undefined : JSON.stringify(cialo)
    });
    const tekst = await odpowiedz.text();
    let dane = null;
    if (tekst) {
        try {
            dane = JSON.parse(tekst);
        } catch {
            dane = {komunikat: tekst};
        }
    }
    if (!odpowiedz.ok) {
        throw new BladApi(odpowiedz.status, dane?.komunikat ?? odpowiedz.statusText, dane?.szczegoly ?? []);
    }
    return dane;
}

const POLA_FIRMY = [
    {nazwa: 'nazwa', etykieta: 'Nazwa', typ: 'tekst'},
    {nazwa: 'nip', etykieta: 'NIP (10 cyfr)', typ: 'tekst'},
    {nazwa: 'adres.ulica', etykieta: 'Ulica', typ: 'tekst'},
    {nazwa: 'adres.kodPocztowy', etykieta: 'Kod pocztowy (NN-NNN)', typ: 'tekst'},
    {nazwa: 'adres.miasto', etykieta: 'Miasto', typ: 'tekst'},
    {nazwa: 'przedstawiciel', etykieta: 'Przedstawiciel', typ: 'tekst'},
    {nazwa: 'email', etykieta: 'E-mail', typ: 'email'}
];

const KOLUMNY_FIRMY = [
    {etykieta: 'Nazwa', wartosc: (r) => r.nazwa},
    {etykieta: 'NIP', wartosc: (r) => r.nip},
    {etykieta: 'Adres', wartosc: (r) => `${r.adres.ulica}, ${r.adres.kodPocztowy} ${r.adres.miasto}`},
    {etykieta: 'Przedstawiciel', wartosc: (r) => r.przedstawiciel},
    {etykieta: 'E-mail', wartosc: (r) => r.email}
];

const ZASOBY = {
    klienci: {
        tytul: 'Klienci',
        sciezka: '/api/klienci',
        etykietaRekordu: (r) => r.nazwa,
        kolumny: [...KOLUMNY_FIRMY, {etykieta: 'Branża', wartosc: (r) => r.branza ?? ''}],
        pola: [...POLA_FIRMY, {nazwa: 'branza', etykieta: 'Branża', typ: 'tekst', opcjonalne: true}],
        przejscia: [{etykieta: 'Umowy', zasob: 'umowy', pole: 'klientId'}]
    },
    biura: {
        tytul: 'Biura targów',
        sciezka: '/api/biura',
        etykietaRekordu: (r) => r.nazwa,
        kolumny: KOLUMNY_FIRMY,
        pola: POLA_FIRMY,
        przejscia: [
            {etykieta: 'Targi', zasob: 'targi', pole: 'biuroId'},
            {etykieta: 'Umowy', zasob: 'umowy', pole: 'biuroId'}
        ]
    },
    dostawcy: {
        tytul: 'Dostawcy usług',
        sciezka: '/api/dostawcy',
        etykietaRekordu: (r) => r.nazwa,
        kolumny: [...KOLUMNY_FIRMY, {etykieta: 'Rodzaj usługi', wartosc: (r) => r.rodzajUslugi}],
        pola: [...POLA_FIRMY, {nazwa: 'rodzajUslugi', etykieta: 'Rodzaj usługi', enum: 'rodzajUslugi'}],
        przejscia: [{etykieta: 'Zamówienia', zasob: 'zamowienia', pole: 'wykonawcaId'}]
    },
    cennik: {
        tytul: 'Cennik',
        sciezka: '/api/cennik',
        etykietaRekordu: (r) => `${r.typStoiska} / ${r.strefa} / ${formatKwoty(r.cenaZaM2)} zł/m²`,
        kolumny: [
            {etykieta: 'Typ stoiska', wartosc: (r) => r.typStoiska},
            {etykieta: 'Strefa', wartosc: (r) => r.strefa},
            {etykieta: 'Cena za m² [zł]', liczba: true, wartosc: (r) => formatKwoty(r.cenaZaM2)}
        ],
        pola: [
            {nazwa: 'typStoiska', etykieta: 'Typ stoiska', enum: 'typStoiska'},
            {nazwa: 'strefa', etykieta: 'Strefa', enum: 'strefa'},
            {nazwa: 'cenaZaM2', etykieta: 'Cena za m² [zł]', typ: 'liczba'}
        ],
        przejscia: [{etykieta: 'Zamówienia', zasob: 'zamowienia', pole: 'pozycjaCennikaId'}]
    },
    targi: {
        tytul: 'Targi',
        sciezka: '/api/targi',
        etykietaRekordu: (r) => r.nazwa,
        kolumny: [
            {etykieta: 'Nazwa', wartosc: (r) => r.nazwa},
            {etykieta: 'Od', wartosc: (r) => r.dataOd},
            {etykieta: 'Do', wartosc: (r) => r.dataDo},
            {etykieta: 'Biuro targów', wartosc: (r) => r.nazwaBiura}
        ],
        pola: [
            {nazwa: 'nazwa', etykieta: 'Nazwa', typ: 'tekst'},
            {nazwa: 'dataOd', etykieta: 'Data od', typ: 'data'},
            {nazwa: 'dataDo', etykieta: 'Data do', typ: 'data'},
            {nazwa: 'biuroId', etykieta: 'Biuro targów', zasob: 'biura'}
        ],
        filtry: [{pole: 'biuroId', etykieta: 'Biuro', zasob: 'biura'}],
        przejscia: [{etykieta: 'Umowy', zasob: 'umowy', pole: 'targiId'}]
    },
    umowy: {
        tytul: 'Umowy',
        sciezka: '/api/umowy',
        etykietaRekordu: (r) => `${r.numer} (${r.nazwaKlienta})`,
        kolumny: [
            {etykieta: 'Numer', wartosc: (r) => r.numer},
            {etykieta: 'Data zawarcia', wartosc: (r) => r.dataZawarcia},
            {etykieta: 'Klient', wartosc: (r) => r.nazwaKlienta},
            {etykieta: 'Biuro targów', wartosc: (r) => r.nazwaBiura},
            {etykieta: 'Targi', wartosc: (r) => r.nazwaTargow}
        ],
        pola: [
            {nazwa: 'dataZawarcia', etykieta: 'Data zawarcia', typ: 'data'},
            {nazwa: 'klientId', etykieta: 'Klient', zasob: 'klienci'},
            {nazwa: 'biuroId', etykieta: 'Biuro targów', zasob: 'biura'},
            {nazwa: 'targiId', etykieta: 'Targi', zasob: 'targi'}
        ],
        filtry: [
            {pole: 'klientId', etykieta: 'Klient', zasob: 'klienci'},
            {pole: 'biuroId', etykieta: 'Biuro', zasob: 'biura'},
            {pole: 'targiId', etykieta: 'Targi', zasob: 'targi'}
        ],
        przejscia: [{etykieta: 'Zamówienia', zasob: 'zamowienia', pole: 'umowaId'}]
    },
    zamowienia: {
        tytul: 'Zamówienia stoisk',
        sciezka: '/api/zamowienia-stoisk',
        etykietaRekordu: (r) => r.numer,
        kolumny: [
            {etykieta: 'Numer', wartosc: (r) => r.numer},
            {etykieta: 'Data złożenia', wartosc: (r) => r.dataZlozenia},
            {etykieta: 'Umowa', wartosc: (r) => r.numerUmowy},
            {
                etykieta: 'Powierzchnia [m²]',
                liczba: true,
                wartosc: (r) => formatLiczby(r.powierzchniaM2),
                surowa: (r) => r.powierzchniaM2,
                suma: true,
                format: formatLiczby
            },
            {etykieta: 'Typ stoiska', wartosc: (r) => r.typStoiska},
            {etykieta: 'Strefa', wartosc: (r) => r.strefa},
            {etykieta: 'Cena za m² [zł]', liczba: true, wartosc: (r) => formatKwoty(r.cenaZaM2)},
            {etykieta: 'Wykonawca', wartosc: (r) => r.nazwaWykonawcy ?? '—'},
            {
                etykieta: 'Kwota [zł]',
                liczba: true,
                wartosc: (r) => formatKwoty(r.kwota),
                surowa: (r) => r.kwota,
                suma: true,
                format: formatKwoty
            }
        ],
        pola: [
            {nazwa: 'dataZlozenia', etykieta: 'Data złożenia', typ: 'data'},
            {nazwa: 'umowaId', etykieta: 'Umowa', zasob: 'umowy'},
            {nazwa: 'powierzchniaM2', etykieta: 'Powierzchnia [m²]', typ: 'liczba'},
            {nazwa: 'pozycjaCennikaId', etykieta: 'Pozycja cennika', zasob: 'cennik'},
            {nazwa: 'wykonawcaId', etykieta: 'Wykonawca zabudowy (opcjonalnie)', zasob: 'dostawcy', opcjonalne: true}
        ],
        filtry: [
            {pole: 'umowaId', etykieta: 'Umowa', zasob: 'umowy'},
            {pole: 'wykonawcaId', etykieta: 'Wykonawca', zasob: 'dostawcy'},
            {pole: 'pozycjaCennikaId', etykieta: 'Pozycja cennika', zasob: 'cennik'}
        ],
        przejscia: [{etykieta: 'Należność', zasob: 'naleznosci', pole: 'zamowienieId'}]
    },
    naleznosci: {
        tytul: 'Należności',
        sciezka: '/api/naleznosci',
        tylkoOdczyt: true,
        etykietaRekordu: (r) => r.numerZamowienia,
        kolumny: [
            {etykieta: 'Zamówienie', wartosc: (r) => r.numerZamowienia},
            {
                etykieta: 'Kwota [zł]',
                liczba: true,
                wartosc: (r) => formatKwoty(r.kwota),
                surowa: (r) => r.kwota,
                suma: true,
                format: formatKwoty
            },
            {etykieta: 'Termin płatności', wartosc: (r) => r.terminPlatnosci},
            {etykieta: 'Status', wartosc: (r) => r.status},
            {etykieta: 'Data opłaty', wartosc: (r) => r.dataOplaty ?? '—'}
        ],
        filtry: [
            {pole: 'status', etykieta: 'Status', opcje: ENUMY.statusNaleznosci},
            {pole: 'zamowienieId', etykieta: 'Zamówienie', zasob: 'zamowienia'}
        ],
        akcje: [
            {
                etykieta: 'Opłać',
                widoczna: (r) => r.status === 'NIEOPLACONA',
                komunikat: 'Należność oznaczona jako opłacona.',
                wykonaj: (r) => api('PATCH', `/api/naleznosci/${r.id}/oplac`)
            },
            {
                etykieta: 'Zmień termin',
                komunikat: 'Zmieniono termin płatności.',
                wykonaj: async (r) => {
                    const termin = prompt('Nowy termin płatności (RRRR-MM-DD):', r.terminPlatnosci);
                    if (termin) {
                        await api('PATCH', `/api/naleznosci/${r.id}/termin`, {terminPlatnosci: termin});
                    }
                }
            }
        ]
    }
};

const stan = {klucz: 'klienci', filtry: {}, edycja: null, cache: {}};
const komunikat = document.getElementById('komunikat');

function pokazKomunikat(tekst, rodzaj, szczegoly = []) {
    zastap(komunikat,
        el('strong', {}, tekst),
        szczegoly.length ? el('ul', {}, szczegoly.map((s) => el('li', {}, s))) : null
    );
    komunikat.className = rodzaj;
    komunikat.hidden = false;
}

function ukryjKomunikat() {
    komunikat.hidden = true;
}

function obsluzBlad(blad) {
    if (blad instanceof BladApi) {
        pokazKomunikat(`Błąd ${blad.status}: ${blad.message}`, 'blad', blad.szczegoly);
    } else {
        pokazKomunikat(`Błąd: ${blad.message}`, 'blad');
    }
}

async function pobierz(klucz) {
    return api('GET', ZASOBY[klucz].sciezka);
}

async function wczytaj() {
    const zasob = ZASOBY[stan.klucz];
    const potrzebne = new Set([stan.klucz]);
    for (const element of [...(zasob.pola ?? []), ...(zasob.filtry ?? [])]) {
        if (element.zasob) {
            potrzebne.add(element.zasob);
        }
    }
    try {
        await Promise.all([...potrzebne].map(async (klucz) => {
            stan.cache[klucz] = await pobierz(klucz);
        }));
    } catch (blad) {
        obsluzBlad(blad);
    }
}

async function pokaz(klucz, filtry = {}) {
    stan.klucz = klucz;
    stan.filtry = {...filtry};
    stan.edycja = null;
    ukryjKomunikat();
    location.hash = klucz;
    await wczytaj();
    rysuj();
}

async function odswiez() {
    await wczytaj();
    rysuj();
}

async function wykonaj(dzialanie, tekstSukcesu) {
    try {
        await dzialanie();
        await odswiez();
        if (tekstSukcesu) {
            pokazKomunikat(tekstSukcesu, 'ok');
        }
    } catch (blad) {
        obsluzBlad(blad);
    }
}

const przefiltruj = (wiersze) => wiersze.filter((r) => Object.entries(stan.filtry)
    .every(([pole, wartosc]) => !wartosc || String(r[pole]) === wartosc));

function opcjeFiltra(filtr) {
    if (filtr.opcje) {
        return filtr.opcje.map((o) => ({wartosc: o, etykieta: o}));
    }
    return (stan.cache[filtr.zasob] ?? []).map((r) => ({
        wartosc: String(r.id),
        etykieta: ZASOBY[filtr.zasob].etykietaRekordu(r)
    }));
}

function rysujZakladki() {
    zastap(document.getElementById('zakladki'), Object.entries(ZASOBY).map(([klucz, zasob]) => el('button', {
        type: 'button',
        class: klucz === stan.klucz ? 'aktywna' : '',
        onclick: () => pokaz(klucz)
    }, zasob.tytul)));
}

function rysujFiltry() {
    const filtry = ZASOBY[stan.klucz].filtry ?? [];
    const kontener = document.getElementById('filtry');
    if (!filtry.length) {
        zastap(kontener);
        return;
    }
    zastap(kontener,
        el('strong', {}, 'Filtry:'),
        filtry.map((filtr) => el('label', {}, filtr.etykieta, el('select', {
                onchange: (zdarzenie) => {
                    stan.filtry[filtr.pole] = zdarzenie.target.value;
                    rysujTabele();
                }
            },
            el('option', {value: ''}, 'wszystkie'),
            opcjeFiltra(filtr).map((o) => el('option', {
                value: o.wartosc,
                selected: stan.filtry[filtr.pole] === o.wartosc
            }, o.etykieta))))),
        el('button', {
            type: 'button',
            onclick: () => {
                stan.filtry = {};
                rysujFiltry();
                rysujTabele();
            }
        }, 'Wyczyść filtry')
    );
}

function akcjeWiersza(zasob, rekord) {
    const przyciski = [];
    for (const przejscie of zasob.przejscia ?? []) {
        przyciski.push(el('button', {
            type: 'button',
            onclick: () => pokaz(przejscie.zasob, {[przejscie.pole]: String(rekord.id)})
        }, przejscie.etykieta));
    }
    for (const akcja of zasob.akcje ?? []) {
        if (!akcja.widoczna || akcja.widoczna(rekord)) {
            przyciski.push(el('button', {
                type: 'button',
                onclick: () => wykonaj(() => akcja.wykonaj(rekord), akcja.komunikat)
            }, akcja.etykieta));
        }
    }
    if (!zasob.tylkoOdczyt) {
        przyciski.push(el('button', {
            type: 'button',
            onclick: () => {
                stan.edycja = rekord;
                ukryjKomunikat();
                rysujFormularz();
                document.getElementById('formularz-sekcja').scrollIntoView();
            }
        }, 'Edytuj'));
        przyciski.push(el('button', {
            type: 'button',
            onclick: () => {
                if (confirm(`Usunąć: ${zasob.etykietaRekordu(rekord)}?`)) {
                    wykonaj(() => api('DELETE', `${zasob.sciezka}/${rekord.id}`), 'Usunięto rekord.');
                }
            }
        }, 'Usuń'));
    }
    return przyciski;
}

function rysujTabele() {
    const zasob = ZASOBY[stan.klucz];
    const kontener = document.getElementById('tabela');
    const wiersze = przefiltruj(stan.cache[stan.klucz] ?? []);
    if (!wiersze.length) {
        zastap(kontener,el('p', {class: 'pusto'}, 'Brak danych.'));
        return;
    }
    const naglowek = el('tr', {},
        zasob.kolumny.map((k) => el('th', {class: k.liczba ? 'num' : ''}, k.etykieta)),
        el('th', {}, 'Akcje'));
    const cialo = wiersze.map((rekord) => el('tr', {},
        zasob.kolumny.map((k) => el('td', {class: k.liczba ? 'num' : ''}, k.wartosc(rekord))),
        el('td', {class: 'akcje'}, akcjeWiersza(zasob, rekord))));
    const stopka = zasob.kolumny.some((k) => k.suma)
        ? el('tfoot', {}, el('tr', {},
            zasob.kolumny.map((k, indeks) => el('td', {class: k.liczba ? 'num' : ''},
                k.suma ? k.format(wiersze.reduce((suma, r) => suma + Number(k.surowa(r)), 0)) : (indeks === 0 ? 'Suma' : ''))),
            el('td')))
        : null;
    zastap(kontener,
        el('table', {}, el('thead', {}, naglowek), el('tbody', {}, cialo), stopka),
        el('p', {class: 'licznik'}, `Wierszy: ${wiersze.length}`)
    );
}

function poleWejscia(pole, rekord) {
    const wartosc = rekord ? wartoscSciezki(rekord, pole.nazwa) : undefined;
    const tekst = wartosc === undefined || wartosc === null ? '' : String(wartosc);
    if (pole.enum || pole.zasob) {
        const opcje = pole.enum
            ? ENUMY[pole.enum].map((o) => ({wartosc: o, etykieta: o}))
            : (stan.cache[pole.zasob] ?? []).map((r) => ({
                wartosc: String(r.id),
                etykieta: ZASOBY[pole.zasob].etykietaRekordu(r)
            }));
        return el('select', {name: pole.nazwa},
            el('option', {value: ''}, pole.opcjonalne ? '— brak —' : '— wybierz —'),
            opcje.map((o) => el('option', {value: o.wartosc, selected: o.wartosc === tekst}, o.etykieta)));
    }
    const typy = {tekst: 'text', email: 'email', liczba: 'number', data: 'date'};
    return el('input', {
        name: pole.nazwa,
        type: typy[pole.typ],
        step: pole.typ === 'liczba' ? '0.01' : false,
        value: tekst
    });
}

function rysujFormularz() {
    const zasob = ZASOBY[stan.klucz];
    const sekcja = document.getElementById('formularz-sekcja');
    sekcja.hidden = Boolean(zasob.tylkoOdczyt);
    if (zasob.tylkoOdczyt) {
        return;
    }
    const edytowany = stan.edycja;
    document.getElementById('formularz-tytul').textContent = edytowany
        ? `Edycja: ${zasob.etykietaRekordu(edytowany)}`
        : 'Dodaj nowy rekord';
    zastap(document.getElementById('formularz'),
        zasob.pola.map((pole) => el('label', {}, pole.etykieta, poleWejscia(pole, edytowany))),
        el('div', {class: 'przyciski'},
            el('button', {type: 'submit'}, edytowany ? 'Zapisz zmiany' : 'Dodaj'),
            edytowany ? el('button', {
                type: 'button',
                onclick: () => {
                    stan.edycja = null;
                    rysujFormularz();
                }
            }, 'Anuluj') : null)
    );
}

function rysuj() {
    document.getElementById('tytul').textContent = ZASOBY[stan.klucz].tytul;
    rysujZakladki();
    rysujFiltry();
    rysujTabele();
    rysujFormularz();
}

function zbudujCialo(zasob, formularz) {
    const cialo = {};
    for (const pole of zasob.pola) {
        const surowa = formularz.elements[pole.nazwa].value.trim();
        let wartosc = surowa === '' ? null : surowa;
        if (wartosc !== null && (pole.typ === 'liczba' || pole.zasob)) {
            wartosc = Number(wartosc);
        }
        ustawSciezke(cialo, pole.nazwa, wartosc);
    }
    return cialo;
}

document.getElementById('formularz').addEventListener('submit', async (zdarzenie) => {
    zdarzenie.preventDefault();
    const zasob = ZASOBY[stan.klucz];
    const edytowany = stan.edycja;
    const cialo = zbudujCialo(zasob, zdarzenie.target);
    try {
        if (edytowany) {
            await api('PUT', `${zasob.sciezka}/${edytowany.id}`, cialo);
        } else {
            await api('POST', zasob.sciezka, cialo);
        }
        stan.edycja = null;
        await odswiez();
        pokazKomunikat(edytowany ? 'Zapisano zmiany.' : 'Dodano rekord.', 'ok');
    } catch (blad) {
        obsluzBlad(blad);
    }
});

const poczatkowy = location.hash.slice(1);
pokaz(ZASOBY[poczatkowy] ? poczatkowy : 'klienci');
