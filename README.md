# Pana Visuals

Визуальный клиент для Minecraft **26.3** на Fabric: кастомный интерфейс, HUD, шейдерные эффекты, косметика и утилиты для PvP-серверов.

## Возможности

- **Интерфейс** — ClickGUI, главное меню, экраны паузы и настроек, менеджер аккаунтов, языки RU / UK / EN.
- **HUD** — Watermark, Target HUD, эффекты, кулдауны, бинды, броня, инвентарь, кастомный хотбар, медиаплеер и уведомления. Элементы HUD поддерживают редактор размещения.
- **Визуал** — Shader Player, TargetESP, Trails, Particles, Jump Circle, China Hat, Kill / Attack Effect, Motion Blur, ColorPlus, Atmosphere, Shader Sky, Item Physics, Prediction и другие модули.
- **Косметика** — каталог моделей, питомцы, эмоции и граффити. В текущей сборке 26.3 legacy runtime Pulse Cosmetics для 1.21.4 отключён; эти возможности нельзя считать доступными в релизном JAR до завершения порта.
- **WebPanels** — браузерные панели в мире. Для Minecraft 26.3 используется встроенная зависимость MCEF Modern; старый локальный libs/mcef.jar остаётся compile-only и не упаковывается.
- **Утилиты** — макросы, GPS, друзья, бинарные конфиги, Fast Swap, Item Swap, Item Scroller, Streamer Mode и другие.

## Установка

1. Установите **Java 25**.
2. Установите **Fabric Loader 0.20.1 или новее** для Minecraft **26.3**.
3. Положите в папку mods Fabric API **0.170.0+26.3** и JAR **Pana Visuals**.
4. Запустите игру. ClickGUI открывается на **Right Shift**.

Не устанавливайте старые сборки EnoughVisuals для Minecraft 1.21.4 в профиль 26.3. До завершения отдельного порта legacy Pulse Cosmetics эти функции не входят в runtime-сборку 26.3.

## Сборка из исходников

Нужен **JDK 25**. Для запуска dev-клиента и некоторых нативных компонентов проект ориентирован на Windows.

```bash
./gradlew runClient
./gradlew remapJar
./gradlew test
./gradlew check
```

Ключ FunTime Events не хранится в репозитории: задайте переменную ENOUGH_FUNTIME_EVENTS_API_KEY или положите funtime.events.api-key в run/enoughvisuals-dev.properties.

## Релизы

Тег вида v2.6 запускает GitHub Action (.github/workflows/release.yml): он собирает JAR на Windows и публикует его в Releases. Вручную: вкладка Actions → Release → Run workflow.

Версия мода берётся из Info.VERSION. Версии Minecraft, Fabric Loader и Fabric API задаются в gradle.properties.

## Лицензия

Проект распространяется под GNU GPL v3. Сторонние компоненты могут распространяться на условиях собственных лицензий.

## HUD Editor

- Shift + left-drag — перемещение HUD-элемента.
- Right-click — открыть настройки элемента.
- Shift + right-click по пустому месту — добавить HUD-элемент.
- Редактор активен только при включённом HUD module.

## ClickGUI

- Адаптивная композиция с навигацией, настройками и правой информационной панелью.
- Отображаются FPS и использование Java heap.
- Доступны четыре Liquid Glass пресета и сброс к Standard.
- Быстрое действие открывает in-game AI Assistant.