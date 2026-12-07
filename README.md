# DES Bottleneck Studio
### Webowe Narzędzie do Wizualnego Modelowania Procesów i Dynamicznej Detekcji Wąskich Gardeł

> **Projekt zrealizowany w ramach pracy inżynierskiej**  
> **Kierunek:** Informatyczne Systemy Automatyki (Specjalność: Przemysł 4.0)  
> **Stos technologiczny:** Java 21 LTS • Spring Boot 3 • React 18 • TypeScript • React Flow • Tailwind CSS • Recharts

---

## 📌 O Projekcie

**DES Bottleneck Studio** to specjalistyczne środowisko badawczo-inżynierskie łączące wydajny algorytmiczny silnik **Symulacji Zdarzeń Dyskretnych (Discrete Event Simulation – DES)** z interaktywnym, webowym edytorem procesów i zaawansowanym modułem analitycznym.

Sercem analitycznym systemu jest implementacja **metody Rosera (Active Period Method / Shifting Bottleneck Detection)**, aparatury **teorii kolejek (notacja Kendalla $A/B/c/K$, modele $M/M/1$, $M/M/c$, $M/M/1/K$, Prawo Little'a $L = \lambda W$)** oraz modelowanie zjawisk blokowania buforów skończonych w reżimie **BAS (Blocking-After-Service)** i głodzenia maszyn (*Starvation*).

Aplikacja została zaprojektowana w **akademickim stylu inżynierskim** (wzorowanym na środowiskach takich jak MATLAB, Simulink, LabVIEW oraz publikacjach IEEE/Elsevier), oferując narzędzia bezpośrednio wspierające badania i redakcję pracy dyplomowej (automatyczny generator tabel LaTeX, eksport śladu FEL do CSV, weryfikację teoretyczną).

---

## ✨ Kluczowe Funkcjonalności

### 1. Dwa Komplementarne Tryby Badań
* **Tryb Badawczy (Krokowy / FEL Live Replay)**:
  * Rejestracja i odtwarzanie pełnego śladu zdarzeń z kolejki zdarzeń przyszłych (*Future Event List – FEL*).
  * Panel aparatury laboratoryjnej: *Play / Pauza*, krok w przód ($\Delta k = +1$), krok w tył ($\Delta k = -1$), reset do stanu początkowego ($t_0 = 0.000\text{ s}$).
  * Oś czasu (scrubber) z precyzyjnym zegarem czasu ciągłego $t_{\text{sim}}$ w milisekundach.
  * Mnożniki taktowania zegara odtwarzacza ($0.5\times, 1.0\times, 2.0\times, 5.0\times$).
  * Pasek informacyjny zdarzeń FEL z dynamicznym podświetleniem aktywnego wierzchołka $v_i \in V$, krawędzi transferowej $e_{ij} \in E$ oraz alertów blokowania BAS.
* **Tryb Analityczny (Wsadowy Monte Carlo)**:
  * Błyskawiczna symulacja długich horyzontów czasowych ($T_{\text{sim}} \ge 10\,000\text{ s}$) z wydajnością silnika przekraczającą **$200\,000$ zdarzeń/s**.
  * Wyznaczanie zagregowanych charakterystyk stochastycznych (przepustowość $\lambda_{\text{out}}$, Lead Time $\overline{W}$, czasy oczekiwania $\overline{W}_q$, utylizacja $\rho$).

### 2. Zaawansowana Detekcja Wąskich Gardeł (Metoda Rosera)
* Eliminacja kardynalnego błędu tradycyjnej analizy utylizacji $\rho$, która w obecności buforów skończonych błędnie klasyfikuje zablokowane maszyny downstream jako wąskie gardła.
* Śledzenie nieprzerwanych stanów aktywności maszyn (*Active Period*) i wyznaczanie wskaźnika Rosera $\beta_{\text{Roser}}$.
* Wizualne wyróżnienie wąskiego gardła na schemacie blokowym (podwójna ramka inżynierska, identyfikator ze wskaźnikiem procentowym i gwiazdką $(*)$).

### 3. Akademicka Weryfikacja Teoretyczna (Prawo Little'a)
* Automatyczne wyznaczanie empirycznej liczby jednostek w systemie:  
  $$L_{\text{emp}} = \sum_{j} \overline{L}_{q, j} + \sum_{i} \left(\rho_{\text{proc}, i} + \rho_{\text{blocked}, i}\right)$$
* Porównanie z teoretyczną wartością wynikającą z Prawa Little'a:  
  $$L_{\text{teor}} = \lambda_{\text{out}} \cdot \overline{W}$$
* Obliczenie błędu względnego $\epsilon_{\text{Little}} = \frac{|L_{\text{emp}} - L_{\text{teor}}|}{L_{\text{teor}}} \times 100\%$ (potwierdzona wysoka zbieżność bilansu przepływu dla układów w stanie ustalonym).

### 4. Narzędzia do Publikacji i Redakcji Pracy Dyplomowej
* **Generator Tabeli LaTeX**: jednym kliknięciem generuje gotowy, poprawny kod środowiska `\begin{table} \begin{tabular} ... \end{tabular} \end{table}` z wynikami symulacji, gotowy do wklejenia w Overleaf.
* **Eksport Śladu Zdarzeń do CSV**: natychmiastowe pobranie historii symulacji krokowej do pliku `.csv` (krok, czas ciągły, typ zdarzenia FEL, węzeł, stan jednostek) do dalszej analizy w Pythonie (Pandas, SciPy), R lub MATLABie.
* **Dwa Motywy Wizualne**:
  * **Motyw Publikacja / Rzutnik (Jasny / Paper Lab)** — stylizowany na papier wydruku pracy inżynierskiej i artykułów IEEE (wysoki kontrast, idealny na rzutnik podczas seminarium i do zrzutów ekranu do pracy).
  * **Motyw Stacja Robocza (Grafit / Lab Dark)** — techniczny, stonowany styl stacji roboczej CAD/Simulink.

### 5. Interaktywny Schemat Blokowy (Węzły Inżynierskie)
* **Stanowisko ($S_i$ / $M_i$)**: $c$ kanałów równoległych ($M/M/c$), notacja rozkładu czasu $T_s$, stany operacyjne na żywo (`RUN`, `BLOCKED [BAS]`, `STARVED`, `IDLE`), wskaźnik utylizacji $\rho_i$.
* **Bufor ($Q_j$)**: pojemność $K$, dyscyplina FIFO/LIFO, **dyskretna matryca fizycznych slotów bufora** (wizualizacja zapełnienia komórek pamięci na żywo) z ostrzeżeniem przed blokadą BAS przy 100% zapełnienia.
* **Źródło ($Src$)**: generator wejść z procesem nadejść Poissona ($\lambda = 1 / E[T_a]$).
* **Ujście ($Snk$)**: rejestrator ukończonych jednostek $N_{\text{exit}}$ i pomiaru całkowitego czasu przejścia (*Lead Time*).
* **Rozgałęzienie ($R$)**: routing stochastyczny $P(e_{ij})$ lub polityka najkrótszej kolejki (JSQ).

---

## 📁 Struktura Repozytorium

```
antigravity_1/
├── README.md                           # Główny opis projektu i instrukcja wdrożenia
├── docs/                               # Materiały dokumentacyjne i tekst pracy dyplomowej (poza repozytorium Git)
├── backend/                            # Serwis Spring Boot 3 / Java 21 LTS
│   ├── pom.xml                         # Zależności Maven (Spring Boot Web, Validation, Jackson)
│   └── src/
│       ├── main/java/com/des/bottleneck/
│       │   ├── core/                   # Czysty rdzeń algorytmiczny DES (Domain Core - zero frameworka)
│       │   │   ├── engine/             # SimulationEngine, Clock, Event, FutureEventList (FEL)
│       │   │   ├── node/               # SourceNode, QueueNode, ServerNode, RouterNode, SinkNode
│       │   │   ├── distribution/       # Exp, Erlang, Normal, Triangular, Uniform, Constant (PRNG)
│       │   │   ├── bottleneck/         # RoserBottleneckAnalyzer, StateTimelineTracker
│       │   │   ├── model/              # Entity, ServerState, QueueDiscipline, RouteEdge
│       │   │   └── statistics/         # TimeWeightedAccumulator, ObservationAccumulator
│       │   ├── dto/                    # Kontrakty DTO (SimulationRequestDto, StepFrameDto, itp.)
│       │   ├── service/                # SimulationService, ProcessModelCompiler
│       │   └── controller/             # SimulationController (REST API)
│       └── test/                       # Testy jednostkowe, walidacja M/M/1 i testy integracyjne
└── frontend/                           # Kliencka stacja robocza (React 18 + Vite + TypeScript)
    ├── package.json                    # Zależności npm (@xyflow/react, recharts, lucide-react)
    ├── vite.config.ts                  # Konfiguracja Vite z proxy na backend (/api -> :8080)
    ├── tailwind.config.js              # Konfiguracja stylów Tailwind CSS
    └── src/
        ├── components/
        │   ├── canvas/                 # ProcessCanvas: siatka inżynierska, MiniMap, kontrolki
        │   ├── nodes/                  # Widoki węzłów: ServerNode, QueueNode, Source, Sink, Router
        │   ├── toolbar/                # Pasek aparatury: metryki grafu G=(V,E), motywy, szablony
        │   ├── player/                 # SimulationPlayerBar: sterownik FEL, chronometr, scrubber
        │   ├── inspector/              # NodeInspector: wzory LaTeX gęstości f(t), parametry Kendall
        │   └── dashboard/              # AnalyticsDashboard: Prawo Little'a, wykresy, tabela LaTeX
        ├── context/                    # SimulationContext: stan globalny, pętla animacji, motywy
        └── types/                      # Interfejsy TypeScript (SimulationStepFrame, ProcessNodeData)
```

---

## 🛠️ Architektura i Wzorce Projektowe

Projekt zrealizowano w oparciu o pryncypia **Clean Architecture** i architekturę heksagonalną (*Ports and Adapters*):

1. **Niezależny Rdzeń Domenowy (`com.des.bottleneck.core`)**:
   * Całkowity brak zależności do frameworka Spring, adnotacji bazodanowych czy bibliotek webowych.
   * Czysta Java 21 wykorzystująca rekordy (`record`), typy zapieczętowane (`sealed classes`), interfejsy funkcyjne oraz wzorzec *Visitor / Double Dispatch*.
   * Kolejka Zdarzeń Przyszłych (*Future Event List – FEL*) zaimplementowana na kopcu binarnym (`java.util.PriorityQueue`) ze złożonością operacji $O(\log n)$.
2. **Kompilator Modelu (`ProcessModelCompiler`)**:
   * Tłumaczy deklaratywną reprezentację grafu DTO przesyłaną z frontendu na połączone w pamięci obiekty domenowe węzłów z zachowaniem walidacji topologicznej.
3. **Determinizm Pseudolosowy**:
   * Wsparcie dla powtarzalności eksperymentów badawczych poprzez parametryzację ziarnem generatora liczb pseudolosowych (*PRNG Seed*).

---

## 🚀 Instrukcja Uruchomienia

### 1. Wymagania systemowe
* **Java Development Kit (JDK) 21 LTS** (np. Eclipse Temurin, Microsoft OpenJDK, Oracle JDK)
* **Apache Maven 3.9+**
* **Node.js 18+** oraz **npm**

---

### 2. Uruchomienie Backendu (Spring Boot)

Otwórz terminal w katalogu głównym projektu:

```powershell
cd backend
mvn clean spring-boot:run
```

* Backend uruchomi się pod adresem: `http://localhost:8080`
* Test stanu serwera (Health Check):
  ```powershell
  curl http://localhost:8080/api/simulation/health
  ```
  Odpowiedź:
  ```json
  {
    "status": "UP",
    "engine": "DES Java 21 Core",
    "bottleneckMethod": "Roser Active Period Method"
  }
  ```

---

### 3. Uruchomienie Frontendu (React + Vite)

W drugim terminalu przejdź do katalogu frontendu:

```powershell
cd frontend
npm install
npm run dev
```

* Interfejs graficzny jest dostępny w przeglądarce pod adresem: **[http://localhost:3000](http://localhost:3000)**.
* Serwer Vite automatycznie przekazuje zapytania `/api/*` przez wbudowane proxy na port `8080`.

---

### 4. Uruchomienie Testów Automatycznych

Weryfikacja testów jednostkowych, testów kontrolerów oraz matematycznej walidacji modeli kolejkowych:

```powershell
cd backend
mvn test
```

Zestaw testów obejmuje:
* `SimulationControllerTest` — testy integracji API REST i walidacji błędów modeli.
* `QueueingTheoryValidationTest` — formalna weryfikacja numeryczna względem analitycznych wzorów teorii kolejek $M/M/1$.
* `RoserBottleneckAnalyzerTest` — weryfikacja algorytmu Rosera w scenariuszach z blokowaniem BAS i głodzeniem.

Kompilacja i weryfikacja typów frontendu:
```powershell
cd frontend
npm run build
```

---

## 📡 Specyfikacja REST API

| Metoda | Endpoint | Opis | Przykładowe Body / Wynik |
|---|---|---|---|
| `POST` | `/api/simulation/batch` | Uruchomienie szybkiej symulacji wsadowej (Monte Carlo) dla zadanego horyzontu $T_{\text{max}}$. | Zwraca metryki zagregowane: $\lambda_{\text{out}}$, $\overline{W}$, $\overline{W}_q$, utylizację maszyn, wskaźniki Rosera i węzeł wąskiego gardła. |
| `POST` | `/api/simulation/trace` | Generowanie klatka po klatce śladu zdarzeń z kolejki FEL do animacji krokowej. | Zwraca tablicę `frames[]` ze stanem maszyn, zapełnieniem slotów buforów, opisem zdarzenia w języku polskim i aktywnym węzłem. |
| `POST` | `/api/simulation/validate` | Walidacja poprawności formalnej i topologicznej grafu procesu. | Zwraca `{ "valid": true/false, "errors": [...] }`. |
| `GET` | `/api/simulation/health` | Diagnostyka gotowości silnika symulacji. | Zwraca status `UP`, wersję silnika DES i nazwę metody detekcji wąskich gardeł. |

---

## 🔬 Podstawy Matematyczne i Teoretyczne

### 1. Notacja Kendalla
Procesy obsługi modelowane są w standardowej notacji $A/B/c/K/m/Z$:
* $A$ — rozkład czasu między nadejściami ($M$ = wykładniczy, $D$ = deterministyczny, $G$ = ogólny).
* $B$ — rozkład czasu obsługi stanowiska.
* $c$ — liczba równoległych kanałów obsługi ($c \ge 1$).
* $K$ — maksymalna pojemność systemu (bufor + stanowisko; $K < \infty$ wywołuje blokowanie BAS).
* $Z$ — dyscyplina kolejkowania (FIFO, LIFO).

### 2. Rozkłady Prawdopodobieństwa Implementowane w Silniku
* **Wykładniczy (Exponential - strumień Poissona)**:  
  $$f(t) = \lambda e^{-\lambda t}, \quad E[T] = \frac{1}{\lambda}, \quad \text{Var}[T] = \frac{1}{\lambda^2}$$
* **Erlanga ($E_k(\lambda)$)**:  
  Suma $k$ niezależnych zmiennych wykładniczych, modelująca wieloetapowe czasy obsługi i przezbrojeń ($E[T] = \frac{k}{\lambda}$, $\text{Var}[T] = \frac{k}{\lambda^2}$).
* **Normalny (Gaussa)**:  
  $$f(t) = \frac{1}{\sigma \sqrt{2\pi}} \exp\left(-\frac{(t-\mu)^2}{2\sigma^2}\right)$$
* **Trójkątny (Triangular - estymacja ekspercka $a, c, b$)**:  
  Używany w inżynierii procesowej przy braku pełnych danych empirycznych.
* **Jednostajny (Uniform)** oraz **Deterministyczny (Constant)**.

### 3. Algorytm Metody Rosera (Shifting Bottleneck)
Metoda bazuje na analizie okresów aktywności (*Active Periods*):
* Stanowisko $M_i$ w chwili $t$ znajduje się w stanie $S_i(t) \in \{\text{Active}, \text{Blocked}, \text{Starved}\}$.
* Stanowisko jest **aktywne**, gdy przetwarza jednostkę lub uległo awarii w trakcie przetwarzania (nie uważa się za aktywne stanu zablokowania BAS!).
* Wąskim gardłem w przedziale $[t_1, t_2]$ jest stanowisko o **najdłuższym nieprzerwanym okresie aktywności**:
  $$B^* = \arg\max_{i} \left\{ \tau_{\text{active}, i} \right\}$$

---


## 👨‍💻 Autor

* **Autor:** Piotr Lewandowski 
* **Licencja:** Projekt edukacyjny / Praca inżynierska
