# NorthWatch [Satellite Hazard Watch]
**CSC207 Team Members:** Lucas, Shreyas, Hamza, Youssef

## Project domain

Public safety and environmental monitoring. NorthWatch combines satellite observations with river,
weather and fire data to warn small and remote Canadian communities about floods and wildfires.

## Project specification

NorthWatch is a desktop application that helps people responsible for small and remote
Canadian communities see when a flood or wildfire is coming. Users build a watchlist of
communities, check each one's flood and wildfire risk, and compare satellite pictures of
the area from before and after an event. Ratings can be viewed as of a past date to review
past events, and the watchlist is saved between sessions.

## User stories

1. **[Shreyas]** As an emergency coordinator, I want to search for a community by name, pick the right one
   when several places share that name, and save it to a watchlist tied to my account, so that the places
   I am responsible for are there every time I open the app on any computer, even without internet.
2. **[Lucas]** As an emergency coordinator, I want to see a flood-risk rating (Low, Moderate, High or
   Severe) for each of the next 7 days for a saved community, along with the reasons for it, so that I can
   decide whether to warn residents.
3. **[Hamza]** As a rural resident, I want to see active wildfires near my community on a map, how far
   away the nearest one is, and whether the wind is blowing it toward us so that I know whether to prepare
   to leave.
4. **[Youssef]** As an emergency coordinator, I want to compare satellite pictures of my community from
   before and after an event and see how much land was flooded or burned, so that I can tell how much of
   the area a flood or wildfire has affected.

## Use cases

Each member leads one use case: they write most of its interactor, boundaries, controller, presenter,
data access and the part of the screen that triggers it and shows the result. All four use cases are
part of the minimum viable product (MVP). We have chosen to split work this way to minimize confusion and 
make it very easy to implement CA and SOLID principles without teammates being lost on what they should
be working on.

| Use case | Lead | User story | In MVP |
|---|---|---|---|
| UC1 Manage the watchlist | Shreyas | 1 | Yes |
| UC2 Assess flood risk | Lucas | 2 | Yes |
| UC3 Check nearby wildfires | Hamza | 3 | Yes |
| UC4 Compare satellite pictures | Youssef | 4 | Yes |

### UC1 Manage the watchlist (lead: Shreyas)

**Main flow**

1. The user opens the app and signs in (or creates an account), and the system shows their saved
   watchlist.
2. The user types a community name and searches.
3. The system lists the matching Canadian places with their province.
4. The user picks the right place and saves it.
5. The system adds it to the watchlist and keeps it for the next session.

**Alternative flows**

- Wrong password or taken username: the system says so and stays on the sign-in window.
- Continue offline (or close the sign-in window): the system skips the server and keeps the watchlist
  on this computer only.
- Blank search: the system asks the user to type a community name.
- No matches: the system says that no places were found.
- Already saved: the system says so and adds no duplicate.
- Search unavailable: the system shows an error, and the saved watchlist still works.
- No internet: the system keeps the watchlist on this computer and uses that copy until the online copy
  can be reached again.
- Remove or rename: the user removes or renames a saved community, and the system saves the change.

### UC2 Assess flood risk (lead: Lucas)

**Main flow**

1. The user picks a saved community and, optionally, an "as of" date to review a past event.
2. The system gathers the river-flow forecast, the usual flow for that time of year, recent and forecast
   rain, snow and temperature, and recent readings from the nearest river gauge.
3. The system rates each of the next 7 days as Low, Moderate, High or Severe.
4. The system shows the highest rating, the reasons behind it, and a chart of forecast flow against
   usual flow.

**Alternative flows**

- No river gauge within 50 km, or no recent gauge readings: the system rates from the forecasts only and
  reports such.
- River-flow or weather data unavailable: the system shows "Cannot assess" and what is missing, never a
  misleading Low.

### UC3 Check nearby wildfires (lead: Hamza)

**Main flow**

1. The user picks a saved community, a search radius (default 100 km), a period of 1 to 5 days
   (default 3) and, optionally, an "as of" date.
2. The system finds fires detected from space within that radius and period.
3. The system shows them on a map around the community, with the distance and direction of the nearest
   fire and the wind direction.
4. The system rates the wildfire threat as Low, Moderate, High or Severe and lists the reasons.

**Alternative flows**

- No fires found: the system says so and rates the threat Low.
- Fire data unavailable: the system shows an error instead of a rating.
- The user changes the radius or period: the system repeats from step 2.

### UC4 Compare satellite pictures (lead: Youssef)

**Main flow**

1. The user picks a saved community, a hazard (flood or wildfire), a "before" date and an "after" date.
2. The system shows the two satellite pictures side by side.
3. The system shows the share of land flooded or burned in each picture and the change between them.

**Alternative flows**

- A picture is mostly cloud: the system marks its figure as unreliable.
- The "after" date is not later than the "before" date: the system asks for valid dates.
- No picture exists for a date, or the service is unavailable: the system says so.
- A picture was viewed before: the system shows the saved copy, which also works without internet.


## Entities

All entities are plain Java in `entity` and `entity.risk`; none imports Swing, `java.awt`, OkHttp,
org.json or `data_access`.

| Entity | Instance variables | Key methods | Story |
|---|---|---|---|
| `Community` (record) | id, name, province, latitude, longitude | `distanceKmTo`, `bearingTo`, `areaAround` | All |
| `BoundingBox` (record) | minLat, minLon, maxLat, maxLon | `around` (static), `contains`, `toPixel` | 3, 4 |
| `Watchlist` | owner, communities | `add` (no duplicates), `remove`, `rename`, `find` | 1 |
| `Hazard` (enum) | FLOOD, WILDFIRE | — | 2, 3, 4 |
| `RiskLevel` (enum) | LOW, MODERATE, HIGH, SEVERE (from scores 0, 25, 50, 75) | `fromScore`, `atLeast` | 2, 3 |
| `RiskFactor` (record) | description, points | — | 2, 3 |
| `RiskAssessment` | community, hazard, asOf, factors, score (capped at 100), level | `isAtLeast` | 2, 3 |
| `FlowForecast` (record) | firstDay, dailyFlowM3s | `peak`, `peakDay`, `flowOn` | 2 |
| `FlowHistory` (record) | flowsByDayOfYear | `percentileOf`, `median` (over a plus/minus 7-day window) | 2 |
| `WeatherOutlook` (record) | firstDay, precipitationMm, snowfallCm, maxTempC | `maxRainOver`, `warmDays`, `rainOver`, `snowfallOver`, `warmDaysOver` | 2 |
| `RiverGauge` (record) | stationId, name, latitude, longitude | `distanceKmTo` | 2 |
| `GaugeReading` (record) | stationId, time, waterLevelM, dischargeM3s | — | 2 |
| `FireDetection` (record) | latitude, longitude, detectedAt, confidence, radiativePowerMw | `distanceKmTo` | 3 |
| `ImageType` (enum) | NATURAL_COLOUR, FALSE_COLOUR, FLOOD_MAP | — | 4 |
| `SatelliteImage` | type, date, area, width, height, pixels | `affectedFraction`, `unusableFraction` | 4 |

**Risk rules (`entity.risk`)**

| Type | What it is | Story |
|---|---|---|
| `RiskModel<T>` (interface) | Strategy: `assess(community, conditions, asOf)` returns a `RiskAssessment` | 2, 3 |
| `FloodRiskModel`, `FloodConditions` | Flood rules and the data they read (forecast, history, weather, gauge readings) | 2 |
| `FloodRule` (interface) | One flood rule: `check(conditions, day)` gives a reason and points, or nothing. Rules: `RiverFlowRule`, `RainRule`, `SnowmeltRule`, `GaugeRiseRule` | 2 |
| `WildfireRiskModel`, `FireConditions` | Wildfire rules and the data they read (fires, wind direction, radius) | 3 |
| `LandClassifier` (interface) | Strategy: `imageType`, `isAffected(pixel)`, `isUnusable(pixel)` | 4 |
| `WaterClassifier`, `BurnScarClassifier` | Finds flood water / burned land in a picture | 4 |

## API usage

"In our code" means a data access class in this repo calls the API.

| API | What NorthWatch uses it for | Story | Key | Test call | In our code |
|---|---|---|---|---|---|
| [Open-Meteo Geocoding](https://open-meteo.com/en/docs/geocoding-api) | Search Canadian places by name | 1 | None | Yes | Yes (`GeocodingDataAccessObject`) |
| [Course user-data API](https://github.com/CSC207-2026F-UofT/ca-login/blob/db-user/src/main/java/data_access/DBUserDataAccessObject.java) | Sign-in accounts; store each user's watchlist online so it follows them | 1 | None | Server responds | Yes (`CloudWatchlistDataAccessObject`) |
| [Open-Meteo Flood API](https://open-meteo.com/en/docs/flood-api) | 7-day river-flow forecast; daily flow since 1984 for "usual for this time of year" | 2 | None | Yes | Not yet |
| [Open-Meteo Forecast API](https://open-meteo.com/en/docs) | Rain, snow and temperature for the past 30 days and next 7; wind direction | 2, 3 | None | Yes | Not yet |
| [Open-Meteo Historical Weather API](https://open-meteo.com/en/docs/historical-weather-api) | The same weather for past "as of" dates | 2, 3 | None | Yes | Not yet |
| [ECCC GeoMet OGC API](https://eccc-msc.github.io/open-data/msc-geomet/ogc_api_en/) (Water Survey of Canada) | River gauges near a community; real-time and daily water levels and flows | 2 | None | Yes | Not yet |
| [NASA FIRMS Area API](https://firms.modaps.eosdis.nasa.gov/api/area/) | Satellite fire detections in an area for 1 to 5 days | 3 | Free MAP_KEY | Server responds; key needed | Not yet |
| [NASA GIBS](https://nasa-gibs.github.io/gibs-api-docs/) (WMS) | Natural-colour, false-colour and flood-map pictures of an area on a date | 4 | None | Yes | Not yet |

ALL keys should be saved in `config.properties` or environment variables. It should be set as ignored by git.
Even though the keys are public....

---

## Getting started

1. Clone the repo and open the folder in IntelliJ (accept "Load Maven project") or in VS Code with the
   "Extension Pack for Java" installed.
2. Use **JDK 17 or later**. IntelliJ: File -> Project Structure -> SDK. Terminal or VS Code: `mvn -v` must
   report Java 17 or later.
3. Copy `config.example.properties` to `config.properties` and add any API keys you need.
   `config.properties` is ignored by Git — never commit keys or passwords.
4. Run `app.Main`. A sign-in window opens first: sign in, create an account on the course user-data
   server (`userdata.base.url`), or click **Continue offline** to skip it. Then you should see four tabs.
   Tabs whose story is not finished yet show a
   "not implemented yet" message.
5. Run the tests: right-click `src/test/java` -> Run All Tests, or `mvn verify`
   (which also produces the coverage report in `target/site/jacoco/` and Checkstyle warnings).

## Testing

Every story is tested at three levels. `mvn verify` runs all of them except the live checks.

| Level | What it covers | How |
|---|---|---|
| Unit | Entities, risk rules, interactors, presenters | Hand-written fakes; no network, files or GUI |
| Integration | Data access classes; one controller -> interactor -> presenter -> view model chain per story | A local `com.sun.net.httpserver.HttpServer` serving saved responses from `src/test/resources/<api>/`; JUnit `@TempDir` for files |
| End-to-end | One test per story: the real view and full stack, with data access pointed at the local server; the test clicks the button and checks what the screen shows | Components found by `setName`; no `JFrame`, so it runs in CI |
| Live check | One request per API against the real service | Opt-in only: `@EnabledIfEnvironmentVariable(named = "NORTHWATCH_LIVE", matches = "true")`|

## Architecture

The code follows Clean Architecture with the same package names as the course's ca-login starter.
Dependencies only point inward: `view` -> `interface_adapter` -> `use_case` -> `entity`.
`data_access` implements interfaces declared in `use_case`. `app.AppBuilder` is the only class that
knows every concrete class. See **[TEAM_TASKS.md](TEAM_TASKS.md)** for each member's classes and what is left in each,
and **[ARCHITECTURE.md](ARCHITECTURE.md)** for the layer diagram,
the request flow and each member's class checklist, and `plantuml/architecture.puml`.

```
src/main/java/
  app/                 Main, AppBuilder                         (shared, one method pair per story)
  entity/              Community, BoundingBox, Hazard,          (shared contract)
                       RiskLevel, RiskFactor, RiskAssessment
  entity/risk/         RiskModel<T>                             (shared contract, Strategy)
  use_case/shared/     CommunityProvider                        (shared contract)
  use_case/<story>/    InputBoundary, InputData, Interactor,
                       OutputBoundary, OutputData, DataAccessInterface
  interface_adapter/   ViewModel<T>                             (shared, Observer)
  interface_adapter/<story>/  Controller, Presenter, State
  data_access/         DemoCommunityProvider, ApiConfig         (shared)
                       + each member's API / file data access objects
  view/                PlaceholderView                          (shared)
                       + each member's view
src/test/java/         entity tests for the shared contract; one InteractorTest per story
plantuml/              architecture diagram; add one sequence diagram per story
```

### Shared contract (already written — change only by a team-reviewed PR)

| Class | Purpose |
|---|---|
| `entity.Community` | A watched place; distance, bearing and surrounding area. Every story's input. |
| `entity.BoundingBox` | Lat/lon rectangle; converts coordinates to picture pixels. |
| `entity.Hazard`, `entity.RiskLevel` | FLOOD / WILDFIRE; LOW–SEVERE from a 0–100 score. |
| `entity.RiskFactor`, `entity.RiskAssessment` | A rating and the reasons behind it. |
| `entity.risk.RiskModel<T>` | Strategy interface for hazard rules (Lucas and Hamza implement it). |
| `use_case.shared.CommunityProvider` | Where stories 2–4 get communities from. |
| `use_case.shared.DataUnavailableException` | Thrown by data access when data can't be fetched; interactors turn it into a message. |
| `data_access.DemoCommunityProvider` | Peguis First Nation and Jasper, used until the watchlist is ready. |
| `data_access.ApiConfig` | Reads keys from env variables or `config.properties`. |
| `interface_adapter.ViewModel<T>` | View state + change listeners. |
| `app.AppBuilder`, `app.Main` | Composition root; one tab per story. |

### Who owns what

Each member builds their story as a vertical slice through every layer, in their own packages.
Each `use_case/<story>/package-info.java` lists the classes to write.

| Story | Owner | Packages | Data | Design focus |
|---|---|---|---|---|
| 1 Watchlist | Shreyas | `use_case.save_community`, `interface_adapter.save_community`, `entity.Watchlist`, `view.WatchlistView` | Place search API; JSON file + course user-data API | Dependency Inversion (file vs cloud store), Decorator (offline fallback) |
| 2 Flood risk | Lucas | `use_case.flood_risk`, `interface_adapter.flood_risk`, `entity.risk.FloodRiskModel`, `view.FloodRiskView` | River-flow forecast/history, weather, river gauges | Strategy + Open/Closed (`RiskModel`) |
| 3 Wildfires | Hamza | `use_case.nearby_fires`, `interface_adapter.nearby_fires`, `entity.FireDetection`, `entity.risk.WildfireRiskModel`, `view.FireMapView` | Satellite fire detections, wind | Single Responsibility (fetch / parse / score / draw) |
| 4 Satellite | Youssef | `use_case.compare_imagery`, `interface_adapter.compare_imagery`, `entity.SatelliteImage`, `entity.risk.LandClassifier`, `view.ImageCompareView` | Satellite imagery | Decorator (image cache), Strategy (water vs burn classifier), Liskov |

### Rules that keep everyone independent

- **Only edit your own packages** and your own two methods in `AppBuilder`.
- **Interactor input data carries a community id**; look it up with `CommunityProvider`.
  Never depend on another story's classes.
- **No shared data access code.** If two stories call the same API, each writes its own small
  data access interface and class. Merging them later is a planned refactor.
- **Entities and use cases import nothing** from Swing, `java.awt`, OkHttp, org.json or `data_access`.
- **Tests use fakes, never live APIs.** Save sample responses in `src/test/resources`.
- **Keep the GUI responsive:** call controllers inside a `SwingWorker`; update components with
  `SwingUtilities.invokeLater`.

### Workflow

- Branch from `main` as `<story>/<short-description>`, e.g. `flood-risk/interactor`.
- Keep pull requests small (one layer or one thin slice, roughly under 400 lines).
- Fill in the PR template, get one review from a teammate, merge only when CI is green.
- Merge with **Create a merge commit**.
- CI (`.github/workflows/ci.yml`) runs `mvn -B verify`: compile, tests, coverage and Checkstyle.
