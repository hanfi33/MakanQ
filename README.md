# MakanQ – Campus Food-Stall Ordering System (Track 5: Business & Productivity)

Students pre-order from campus food stalls and collect their food with a queue number. Stall owners manage menus, stock, orders and promotions. An AI feature reads 14 days of sales data and suggests promotions, especially closing-time discounts that cut food waste (SDG 12).

* **Backend:** plain Java 17+ (no frameworks, no external libraries)
* **Frontend:** Java Swing GUI, plus a Scanner text menu that uses the same backend
* **Storage:** `.txt` files in the `data` folder
* **AI:** ILMU API (YTL AI Labs), called through `AIHelper.ask(String prompt)`. **Ready to use: the key is already in `config.txt`.**

## Team Arduino Uno
WIX1002 Fundamentals of Programming, Universiti Malaya · FOP Hackathon 2026

| Name | Matric no. | Role |
|---|---|---|
| Satria Ali Hanafi | 26052462 | Introduction, GUI, closing |
| Muhamad Ghausul Afzal bin Asan Mohamed | 26005015 | Student side, model classes, file storage |
| Xiao Chuyang | 25007511 | Admin side, business rules, exceptions |
| Ye Mianjie | 25007456 | Stall-owner side, AI integration |

---

## 1. How to run

### NetBeans (recommended)
1. **File → Open Project** and choose the `MakanQ` folder. It opens as a Maven project because of `pom.xml`. NetBeans needs internet the first time to fetch the Maven build plugins.
2. Press **Run** (F6). The Output window asks `Choose 1 or 2`. Type **2** for the GUI or **1** for the console menu.
   * To skip the question, go to *Project Properties → Run → Arguments* and enter `gui` or `console`.
3. The working folder must be the project folder. That is the default, and it is where `data/`, `config.txt`, `ai_log.txt` and `reports/` live.

### Without an IDE
* Windows: double-click `run.bat`, or run `run.bat gui`
* macOS/Linux: `./run.sh gui`

### Demo logins
| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `admin123` |
| Stall owner (Nasi Lemak Kak Ros) | `kakros` | `owner123` |
| Stall owner (Mamak Corner Ahmad) | `ahmad` | `owner123` |
| Stall owner (Kuih & Drinks Mei Ling) | `meiling` | `owner123` |
| Students | `aiman`, `siti`, `weijie`, `priya`, `hafiz` | `pass123` |

### Refreshing the demo data
The demo data holds about two weeks of order history ending on the day it was generated. To move the dates up to today, run **`makanq.data.SeedData`** (right-click the file → *Run File*). **This resets the `data` folder.** If the data folder is empty, the program also creates the demo data on its first run.

### Demo at night?
Stalls only take orders during their opening hours (business rule 5). For a demo outside those hours, remove the `#` before `DEMO_TIME=12:30` in `config.txt` and the app will treat the current time as 12:30 today.

---

## 2. AI setup (for the evaluator)

**The ILMU AI is ready to use.** For judging, this repo includes a `config.txt` with our team's ILMU API key, so the AI features work straight after you clone and run. The login screen shows **"AI (ILMU) key found"**.

```
ILMU_API_KEY=sk-...        (already filled in)
ILMU_MODEL=ilmu-mini-v3.3
ILMU_BASE_URL=https://api.ilmu.ai/v1
```

The app never hard-codes the key: `Config` reads it from `config.txt` at run time. To use your own key instead, replace the value in `config.txt` (see `config.example.txt`). The key is re-read on every AI request, so no restart is needed.

> Note: this key is shared for the hackathon judging period only and will be revoked afterwards.

**Without a key or internet**, `AIHelper` throws `AIServiceException`. The screen catches it, shows a clear message ("AI service unavailable … showing smart-rule suggestions instead"), labels the result **Smart rules (offline)**, and everything else keeps working.

Every AI reply shown to a user is appended to **`ai_log.txt`**, with the time, user, feature and model.

---

## 3. Users, menus and business rules

| Role | What they can do |
|---|---|
| **Student** | Browse stalls and menus, place an order (cart → preview → confirm → queue number), view orders, cancel PENDING orders, ask the AI what to eat within a budget |
| **Stall owner** | Manage own menu (add/edit/remove, price, stock, daily quota, restock), view and progress orders, reject PENDING orders, sales report (saved to file), AI promotion suggestions → one-click promotion, manage promotions |
| **Admin** | Add/remove stalls, change opening hours, add/remove stall-owner accounts, campus sales summary (saved to file) including food saved by AI promotions |

**Business rules** (all enforced in the service layer and tested in `ServiceTest`):
1. Order status flow: PENDING → PREPARING → READY → COLLECTED. CANCELLED is allowed only from PENDING.
2. A student can cancel only their own order, and only while it is PENDING.
3. Placing an order reduces stock and cancelling restores it. An order fails if stock is too low.
4. Each order has at most 10 items in total, and every quantity is at least 1.
5. A stall takes orders only while it is open.
6. Queue numbers restart at 1 each day for each stall.
7. Total = sum(price × qty) − active promotion discount, in RM with 2 decimal places.
8. A promotion is 1–50% off one item for a time window, and an item can have only one active promotion.
9. Usernames are unique and passwords have at least 6 characters.
10. Only a stall's owner can edit that stall's menu, orders and promotions.

---

## 4. Data file formats (`data` folder)

One record per line, with fields separated by `|`. Files load at startup and are saved after every change. A line that can't be read is skipped and reported with its line number, and the program carries on.

| File | Format | Example line |
|---|---|---|
| `users.txt` | `ROLE\|id\|username\|password\|fullName[\|matricNo or stallId]` | `STUDENT\|U005\|aiman\|pass123\|Muhammad Aiman bin Razak\|25001234` |
| | | `OWNER\|U002\|kakros\|owner123\|Rosnah binti Ismail\|S001` |
| | | `ADMIN\|U001\|admin\|admin123\|Puan Faridah Admin` |
| `stalls.txt` | `id\|name\|location\|openTime\|closeTime\|ownerId` | `S001\|Nasi Lemak Kak Ros\|KK12 Cafeteria\|07:00\|15:00\|U002` |
| `menu.txt` | `id\|stallId\|name\|category\|price\|stockToday\|dailyQuota\|available` | `M001\|S001\|Nasi Lemak Biasa\|Rice\|3.50\|12\|12\|true` |
| `orders.txt` | `id\|studentId\|stallId\|status\|queueNo\|createdAt\|discount\|items` where items = `itemId:name:price:qty;...` | `O0001\|U005\|S001\|COLLECTED\|1\|2026-11-24T07:14\|0.00\|M002:Nasi Lemak Ayam Goreng:8.50:1;M006:Teh O Ais:2.00:2` |
| `promotions.txt` | `id\|menuItemId\|percentOff\|start\|end\|fromAI\|portionsSaved` | `P001\|M013\|10\|2026-12-08T08:00\|2026-12-08T21:00\|false\|0` |

Other files:
* `config.txt`: `KEY=value` settings (API key, model, optional `DEMO_TIME`)
* `ai_log.txt`: every AI reply shown, one block per entry starting with `==== time | user | feature | model`
* `reports/sales_S001_<timestamp>.txt` and `reports/campus_summary_<timestamp>.txt`: saved reports

Text fields may not contain `|`, `;` or `:`. The model setters reject them so the files stay readable.

---

## 5. Project structure (57 classes)

```
src/main/java/makanq/
├── Main.java                 start: choose GUI or console
├── ServiceTest.java          plain-Java tests for rules 1-10 (PASS/FAIL)
├── model/                    User (abstract) → Student, StallOwner, Admin;
│                             Stall, MenuItem, Order, OrderItem, OrderStatus (enum), Promotion, Validate
├── exception/                MakanQException (parent) → AuthenticationException, OutOfStockException,
│                             InvalidOrderException, StallClosedException, UnauthorizedActionException,
│                             InvalidInputException;  AIServiceException
├── data/                     DataStore (arrays + file I/O), Config (config.txt), SeedData (demo data)
├── service/                  AppContext, AuthService, MenuService, OrderService, PromotionService,
│                             ReportService, AdminService, ItemSales, AppClock
├── ai/                       AIHelper (ONLY class that calls the AI), AILogger, SalesAnalyzer, ItemStats,
│                             Suggestion, PromotionAdvisor, MealAdvisor, AdviceResult
├── ui/                       ConsoleMenu, InputHelper (one shared Scanner)
└── gui/                      MainFrame, RolePanel (abstract) → StudentPanel, StallOwnerPanel, AdminPanel;
                              LoginPanel, RegisterPanel, Theme, UiKit, TablePanel, ArrayTableModel,
                              StatusRenderer, PillLabel, BarChartPanel
```

**Layers:** model → DataStore (files) → services (business rules) → two front ends (Swing GUI and console) that share the same `AppContext`. The GUI and console contain no business rules.

---

## 6. Where each requirement is shown

| Requirement | Where |
|---|---|
| Plain arrays + `int` counters, no Collections | `DataStore` (`users[]`/`userCount`, …, `grow` by copying, delete by shifting left), `Order.items[]`/`itemCount`, the cart in `StudentPanel`, `Config` keys/values, `ReportService.salesByItem`. The GUI uses `ArrayTableModel` (backed by `Object[][]`) instead of the Vector-based `DefaultTableModel`. |
| Loops for search/add/delete | `DataStore.find…`, `add…`, `remove…`; bubble sort in `ReportService` |
| Inheritance + polymorphism | `User` → `Student`/`StallOwner`/`Admin`, each overriding `getRole()`, `getMenuOptions()`, `getWelcomeMessage()` and `extraFileFields()`. `RolePanel` → 3 GUI panels overriding `buildTabs()` and `refreshAll()`. Custom exceptions extend `MakanQException`. |
| Custom exceptions | 7 classes in `makanq.exception`, thrown by the services and caught in `ConsoleMenu` and in every GUI action (shown with `JOptionPane`) |
| Input validation, no crashes | `InputHelper` loops on bad numbers. Model setters validate values. The GUI parses numbers into `InvalidInputException`. |
| Text files + reload | `DataStore.loadAll()` / `save…()`, using try-with-resources |
| Reports to file | `ReportService.saveReport()` → `reports/` |
| AI via `AIHelper.ask` + `HttpURLConnection` + String JSON | `makanq.ai.AIHelper` (`buildRequestJson`, `extractContent`, `escapeJson`, `unescapeJson`) |
| AI fallback | `AIServiceException`, caught in `PromotionAdvisor` and `MealAdvisor` |
| AI log | `AILogger` → `ai_log.txt` |
| Scanner text menu | `ConsoleMenu` + `InputHelper` |

---

## 7. How the AI feature works ("Where is the AI?")

1. **SalesAnalyzer** (pure Java, works offline) looks at each item's last 14 days: average daily sales against the portions prepared (sell-through), the week-on-week trend, and the busiest hour. It then applies four rules:
   * **SLOW**: under 50% sells → closing-time discount of 10–30% (less food wasted, SDG 12)
   * **DECLINING**: sales down more than 25% week on week → short 15% promo
   * **STAR**: a best seller that isn't falling → bundle a slow item with it during its busiest hour
   * **PEAK-HOUR**: 40% or more of sales fall in one hour → early-bird deal to spread out the queue
2. **PromotionAdvisor** sends these numbers through `AIHelper.ask()` to the ILMU model, which writes 3 friendly promotion ideas plus a food-waste sentence.
3. If the AI fails, the smart-rule sentences are shown instead. Either way, the owner can turn any suggestion into a real promotion with one click. The admin summary then shows the estimated portions saved.

**Short answer for judges:** *"MakanQ analyses each stall's 14-day sales history to find dishes that are usually left over, falling in popularity, or causing lunch-hour queues. It sends those real numbers to the ILMU AI model, which writes specific promotion ideas such as a 25% closing-time discount on Telur Mata, and the owner can apply one with a single click. If the AI is offline, our own rule engine still gives the same suggestions, so the feature never breaks."*

Students also get **"Ask MakanQ AI what to eat"**: they give a budget and a craving, and the AI picks a meal from the stalls that are open now. The fallback is a best-value pick.

---

## 8. Testing

Run **`makanq.ServiceTest`**. It uses its own `test_data` folder, so real data is untouched. It checks every business rule with a passing and a failing case, plus validation and file reload, and prints `PASS`/`FAIL` (currently 33/33).

## 9. Known limitations
* Passwords are stored as plain text in `users.txt`. That's fine for a course project, but a real system would hash them.
* Data is single-user: two copies of the program running at the same time would overwrite each other's files.
* The "portions saved" figure is an estimate (it assumes half the leftovers sell when discounted).
* The ILMU key in `config.txt` is shared for judging only and will be revoked after the hackathon.
# MakanQ – Campus Food-Stall Ordering System (Track 5: Business & Productivity)

Students pre-order from campus food stalls and collect their food with a queue number. Stall owners manage menus, stock, orders and promotions. An AI feature reads 14 days of sales data and suggests promotions, especially closing-time discounts that cut food waste (SDG 12).

* **Backend:** plain Java 17+ (no frameworks, no external libraries)
* **Frontend:** Java Swing GUI, plus a Scanner text menu that uses the same backend
* **Storage:** `.txt` files in the `data` folder
* **AI:** ILMU API (YTL AI Labs), called through `AIHelper.ask(String prompt)`

---

## 1. How to run

### NetBeans (recommended)
1. **File → Open Project** and choose the `MakanQ` folder. It opens as a Maven project because of `pom.xml`. NetBeans needs internet the first time to fetch the Maven build plugins.
2. Press **Run** (F6). The Output window asks `Choose 1 or 2`. Type **2** for the GUI or **1** for the console menu.
   * To skip the question, go to *Project Properties → Run → Arguments* and enter `gui` or `console`.
3. The working folder must be the project folder. That is the default, and it is where `data/`, `config.txt`, `ai_log.txt` and `reports/` live.

### Without an IDE
* Windows: double-click `run.bat`, or run `run.bat gui`
* macOS/Linux: `./run.sh gui`

### Demo logins
| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `admin123` |
| Stall owner (Nasi Lemak Kak Ros) | `kakros` | `owner123` |
| Stall owner (Mamak Corner Ahmad) | `ahmad` | `owner123` |
| Stall owner (Kuih & Drinks Mei Ling) | `meiling` | `owner123` |
| Students | `aiman`, `siti`, `weijie`, `priya`, `hafiz` | `pass123` |

### Refreshing the demo data
The demo data holds about two weeks of order history ending on the day it was generated. To move the dates up to today, run **`makanq.data.SeedData`** (right-click the file → *Run File*). **This resets the `data` folder.** If the data folder is empty, the program also creates the demo data on its first run.

### Demo at night?
Stalls only take orders during their opening hours (business rule 5). For a demo outside those hours, add `DEMO_TIME=12:30` to `config.txt` and the app will treat the current time as 12:30 today.

---

## 2. AI setup (for the evaluator)

1. Get an ILMU API key from **https://console.ilmu.ai**. The key starts with `sk-`.
2. Copy `config.example.txt` to **`config.txt`** in the project folder (one is already included with a placeholder).
3. Replace the placeholder:
   ```
   ILMU_API_KEY=sk-your-real-key
   ILMU_MODEL=ilmu-mini-v3.3
   ILMU_BASE_URL=https://api.ilmu.ai/v1
   ```
4. Restart, or just press the AI button again, because the key is re-read on every request.

`config.txt` is listed in `.gitignore`, so the real key never goes into the source code or GitHub.

**Without a key or internet**, `AIHelper` throws `AIServiceException`. The screen catches it, shows a clear message ("AI service unavailable … showing smart-rule suggestions instead"), labels the result **Smart rules (offline)**, and everything else keeps working.

Every AI reply shown to a user is appended to **`ai_log.txt`**, with the time, user, feature and model.

---

## 3. Users, menus and business rules

| Role | What they can do |
|---|---|
| **Student** | Browse stalls and menus, place an order (cart → preview → confirm → queue number), view orders, cancel PENDING orders, ask the AI what to eat within a budget |
| **Stall owner** | Manage own menu (add/edit/remove, price, stock, daily quota, restock), view and progress orders, reject PENDING orders, sales report (saved to file), AI promotion suggestions → one-click promotion, manage promotions |
| **Admin** | Add/remove stalls, change opening hours, add/remove stall-owner accounts, campus sales summary (saved to file) including food saved by AI promotions |

**Business rules** (all enforced in the service layer and tested in `ServiceTest`):
1. Order status flow: PENDING → PREPARING → READY → COLLECTED. CANCELLED is allowed only from PENDING.
2. A student can cancel only their own order, and only while it is PENDING.
3. Placing an order reduces stock and cancelling restores it. An order fails if stock is too low.
4. Each order has at most 10 items in total, and every quantity is at least 1.
5. A stall takes orders only while it is open.
6. Queue numbers restart at 1 each day for each stall.
7. Total = sum(price × qty) − active promotion discount, in RM with 2 decimal places.
8. A promotion is 1–50% off one item for a time window, and an item can have only one active promotion.
9. Usernames are unique and passwords have at least 6 characters.
10. Only a stall's owner can edit that stall's menu, orders and promotions.

---

## 4. Data file formats (`data` folder)

One record per line, with fields separated by `|`. Files load at startup and are saved after every change. A line that can't be read is skipped and reported with its line number, and the program carries on.

| File | Format | Example line |
|---|---|---|
| `users.txt` | `ROLE\|id\|username\|password\|fullName[\|matricNo or stallId]` | `STUDENT\|U005\|aiman\|pass123\|Muhammad Aiman bin Razak\|25001234` |
| | | `OWNER\|U002\|kakros\|owner123\|Rosnah binti Ismail\|S001` |
| | | `ADMIN\|U001\|admin\|admin123\|Puan Faridah Admin` |
| `stalls.txt` | `id\|name\|location\|openTime\|closeTime\|ownerId` | `S001\|Nasi Lemak Kak Ros\|KK12 Cafeteria\|07:00\|15:00\|U002` |
| `menu.txt` | `id\|stallId\|name\|category\|price\|stockToday\|dailyQuota\|available` | `M001\|S001\|Nasi Lemak Biasa\|Rice\|3.50\|12\|12\|true` |
| `orders.txt` | `id\|studentId\|stallId\|status\|queueNo\|createdAt\|discount\|items` where items = `itemId:name:price:qty;...` | `O0001\|U005\|S001\|COLLECTED\|1\|2026-11-24T07:14\|0.00\|M002:Nasi Lemak Ayam Goreng:8.50:1;M006:Teh O Ais:2.00:2` |
| `promotions.txt` | `id\|menuItemId\|percentOff\|start\|end\|fromAI\|portionsSaved` | `P001\|M013\|10\|2026-12-08T08:00\|2026-12-08T21:00\|false\|0` |

Other files:
* `config.txt`: `KEY=value` settings (API key, model, optional `DEMO_TIME`)
* `ai_log.txt`: every AI reply shown, one block per entry starting with `==== time | user | feature | model`
* `reports/sales_S001_<timestamp>.txt` and `reports/campus_summary_<timestamp>.txt`: saved reports

Text fields may not contain `|`, `;` or `:`. The model setters reject them so the files stay readable.

---

## 5. Project structure (57 classes)

```
src/main/java/makanq/
├── Main.java                 start: choose GUI or console
├── ServiceTest.java          plain-Java tests for rules 1-10 (PASS/FAIL)
├── model/                    User (abstract) → Student, StallOwner, Admin;
│                             Stall, MenuItem, Order, OrderItem, OrderStatus (enum), Promotion, Validate
├── exception/                MakanQException (parent) → AuthenticationException, OutOfStockException,
│                             InvalidOrderException, StallClosedException, UnauthorizedActionException,
│                             InvalidInputException;  AIServiceException
├── data/                     DataStore (arrays + file I/O), Config (config.txt), SeedData (demo data)
├── service/                  AppContext, AuthService, MenuService, OrderService, PromotionService,
│                             ReportService, AdminService, ItemSales, AppClock
├── ai/                       AIHelper (ONLY class that calls the AI), AILogger, SalesAnalyzer, ItemStats,
│                             Suggestion, PromotionAdvisor, MealAdvisor, AdviceResult
├── ui/                       ConsoleMenu, InputHelper (one shared Scanner)
└── gui/                      MainFrame, RolePanel (abstract) → StudentPanel, StallOwnerPanel, AdminPanel;
                              LoginPanel, RegisterPanel, Theme, UiKit, TablePanel, ArrayTableModel,
                              StatusRenderer, PillLabel, BarChartPanel
```

**Layers:** model → DataStore (files) → services (business rules) → two front ends (Swing GUI and console) that share the same `AppContext`. The GUI and console contain no business rules.

---

## 6. Where each requirement is shown

| Requirement | Where |
|---|---|
| Plain arrays + `int` counters, no Collections | `DataStore` (`users[]`/`userCount`, …, `grow` by copying, delete by shifting left), `Order.items[]`/`itemCount`, the cart in `StudentPanel`, `Config` keys/values, `ReportService.salesByItem`. The GUI uses `ArrayTableModel` (backed by `Object[][]`) instead of the Vector-based `DefaultTableModel`. |
| Loops for search/add/delete | `DataStore.find…`, `add…`, `remove…`; bubble sort in `ReportService` |
| Inheritance + polymorphism | `User` → `Student`/`StallOwner`/`Admin`, each overriding `getRole()`, `getMenuOptions()`, `getWelcomeMessage()` and `extraFileFields()`. `RolePanel` → 3 GUI panels overriding `buildTabs()` and `refreshAll()`. Custom exceptions extend `MakanQException`. |
| Custom exceptions | 7 classes in `makanq.exception`, thrown by the services and caught in `ConsoleMenu` and in every GUI action (shown with `JOptionPane`) |
| Input validation, no crashes | `InputHelper` loops on bad numbers. Model setters validate values. The GUI parses numbers into `InvalidInputException`. |
| Text files + reload | `DataStore.loadAll()` / `save…()`, using try-with-resources |
| Reports to file | `ReportService.saveReport()` → `reports/` |
| AI via `AIHelper.ask` + `HttpURLConnection` + String JSON | `makanq.ai.AIHelper` (`buildRequestJson`, `extractContent`, `escapeJson`, `unescapeJson`) |
| AI fallback | `AIServiceException`, caught in `PromotionAdvisor` and `MealAdvisor` |
| AI log | `AILogger` → `ai_log.txt` |
| Scanner text menu | `ConsoleMenu` + `InputHelper` |

---

## 7. How the AI feature works ("Where is the AI?")

1. **SalesAnalyzer** (pure Java, works offline) looks at each item's last 14 days: average daily sales against the portions prepared (sell-through), the week-on-week trend, and the busiest hour. It then applies four rules:
   * **SLOW**: under 50% sells → closing-time discount of 10–30% (less food wasted, SDG 12)
   * **DECLINING**: sales down more than 25% week on week → short 15% promo
   * **STAR**: a best seller that isn't falling → bundle a slow item with it during its busiest hour
   * **PEAK-HOUR**: 40% or more of sales fall in one hour → early-bird deal to spread out the queue
2. **PromotionAdvisor** sends these numbers through `AIHelper.ask()` to the ILMU model, which writes 3 friendly promotion ideas plus a food-waste sentence.
3. If the AI fails, the smart-rule sentences are shown instead. Either way, the owner can turn any suggestion into a real promotion with one click. The admin summary then shows the estimated portions saved.

**Short answer for judges:** *"MakanQ analyses each stall's 14-day sales history to find dishes that are usually left over, falling in popularity, or causing lunch-hour queues. It sends those real numbers to the ILMU AI model, which writes specific promotion ideas such as a 25% closing-time discount on Telur Mata, and the owner can apply one with a single click. If the AI is offline, our own rule engine still gives the same suggestions, so the feature never breaks."*

Students also get **"Ask MakanQ AI what to eat"**: they give a budget and a craving, and the AI picks a meal from the stalls that are open now. The fallback is a best-value pick.

---

## 8. Testing

Run **`makanq.ServiceTest`**. It uses its own `test_data` folder, so real data is untouched. It checks every business rule with a passing and a failing case, plus validation and file reload, and prints `PASS`/`FAIL` (currently 33/33).

## 9. Known limitations
* Passwords are stored as plain text in `users.txt`. That's fine for a course project, but a real system would hash them.
* Data is single-user: two copies of the program running at the same time would overwrite each other's files.
* The "portions saved" figure is an estimate (it assumes half the leftovers sell when discounted).
