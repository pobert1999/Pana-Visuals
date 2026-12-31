<div align="center">

<img src="src/main/resources/assets/enough/logo/icon.png" width="96" alt="EnoughVisuals">

# EnoughVisuals

Визуальный клиент для Minecraft **26.3** на Fabric: кастомный интерфейс, HUD, шейдерные эффекты, косметика и удобные утилиты для PvP-серверов.

![Minecraft](https://img.shields.io/badge/Minecraft-26.3-62B47A)
![Fabric](https://img.shields.io/badge/Fabric-0.20.1-DBD0B4)
![Java](https://img.shields.io/badge/Java-25-E76F00)

[Telegram](https://t.me/enoughvisuals) · [Changelog](CHANGELOG.md)

</div>

## Возможности

- **Интерфейс** — собственные ClickGUI, главное меню, экраны паузы и настроек, менеджер аккаунтов, выбор языка (RU / UK / EN). Текст рисуется MSDF-шрифтом Inter, иконки — набор Solar.
- **HUD** — Watermark, Target HUD, эффекты, кулдауны, бинды, броня, инвентарь, кастомный хотбар, медиаплеер и уведомления. Все элементы перетаскиваются по сетке.
- **Визуал** — Shader Player (свечение и дым), TargetESP, Trails, Particles, Jump Circle, China Hat, Kill / Attack Effect, Motion Blur, ColorPlus, Atmosphere, Shader Sky, Item Physics, Prediction и ещё около 40 модулей.
- **Косметика** — каталог моделей с предпросмотром, питомцы, колесо эмоций с анимациями персонажа и граффити.
- **WebPanels** — браузерные панели в мире (MCEF/CEF) с пространственным звуком.
- **Утилиты** — макросы, GPS, друзья, сжатые бинарные конфиги (с косметикой), Fast Swap, Item Swap, Item Scroller, Streamer Mode и другие.

## Установка

1. Установите **Java 25**.
2. Установите **Fabric Loader 0.20.1 или новее** для Minecraft **26.3**.
3. Положите в папку `mods` Fabric API **0.170.0+26.3** и JAR EnoughVisuals.
4. Запустите игру. ClickGUI открывается на **Right Shift**.

Не устанавливайте старые сборки EnoughVisuals для Minecraft 1.21.4 в профиль 26.3. Косметика и MCEF в текущей конфигурации проекта имеют отдельные ограничения по runtime-интеграции; проверяйте состав конкретного релизного JAR и его release notes.

## Сборка из исходников

Нужен **JDK 25**. Для запуска dev-клиента и некоторых нативных компонентов проект ориентирован на Windows.

```bash
./gradlew runClient      # запуск клиента в dev-окружении
./gradlew remapJar       # обычный jar: build/libs/enoughvisuals-<версия>.jar
./gradlew test           # юнит-тесты
./gradlew check           # тесты и дополнительные проверки ресурсов
```

Ключ FunTime Events (нужен только для запуска из IDE) не хранится в репозитории: задайте переменную `ENOUGH_FUNTIME_EVENTS_API_KEY` или положите `funtime.events.api-key` в `run/enoughvisuals-dev.properties`.

### Релизы

Тег вида `v2.6` запускает GitHub Action (`.github/workflows/release.yml`): он собирает JAR на Windows и публикует его в [Releases](../../releases). Вручную: вкладка Actions → Release → Run workflow.

Версия мода берётся из `Info.VERSION` (`src/main/java/fun/enoughvisuals/Info.java`). Версии Minecraft, Fabric Loader и Fabric API задаются в `gradle.properties`.

## Структура проекта

```
src/main/java/fun/enoughvisuals/
├── systems/      модули, настройки, конфиги, HUD, сеть, косметика, эмоции
├── ui/           ClickGUI, главное меню, экраны, HUD-элементы
├── utils/        рендер (шейдеры, блюр, шрифты), звук, игрок, система
├── mixins/       миксины Minecraft
└── port/         портированные эффекты и рендереры
src/main/java/fun/wounsee/   мост косметики
cosmetic-build/              вложенная сборка cosmetic-мода
scripts/                     генерация шрифтовых атласов и иконок, тестовые скрипты
native/cef-audio/            нативный мост звука CEF
libs/                        локальные зависимости (MCEF, Pulse, FTE API)
```

### Добавление модуля

1. Создайте класс в `systems/modules/modules/<category>/`, наследуйте `Module` и повесьте `@Register(name, id, description, category)`.
2. Зарегистрируйте его в `EnoughCore.initializeClient()` через `ModuleManager.register(...)`.
3. Добавьте строки перевода в `assets/enough/lang/*.json`.

### Шрифты и иконки

Атласы MSDF генерируются Python-скриптами из `scripts/font-assets` (зависимости — в `requirements.txt`). Проверка атласов входит в `./gradlew check`:

```bash
./gradlew auditFontAssets
```

## Лицензия

Проект распространяется под [GNU General Public License v3](LICENSE). Сторонние компоненты (Solar Icons, FunTimeEventsSDK, MCEF) могут распространяться на условиях собственных лицензий.

### HUD editor controls

- Shift + left-drag a HUD element to move it.
- Right-click a HUD element to open its settings.
- Shift + right-click empty space to add a HUD element.
- The editor is active only while the HUD module is enabled; ordinary gameplay clicks remain unchanged.

### ClickGUI dashboard

- Wider 16:9 layout with module navigation, central controls, and a right information rail.
- Live FPS and Java heap usage are shown in the performance card.
- Four Liquid Glass theme presets can be selected and applied; Reset restores the Standard preset.
- Quick action opens the in-game AI Assistant.
