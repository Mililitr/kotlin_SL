# Weather App

Android приложение для отображения текущей погоды, разработанное на Kotlin с использованием архитектуры MVVM.

## Технологии

- **Язык**: Kotlin
- **Архитектура**: MVVM (Model-View-ViewModel)
- **Сетевое взаимодействие**: Retrofit 2
- **Парсинг JSON**: Gson
- **Асинхронность**: Kotlin Coroutines
- **UI**: Android Views, Material Components
- **Загрузка изображений**: Glide

## Настройка проекта

### 1. Получение API ключа

1. Зарегистрируйтесь на [OpenWeatherMap](https://openweathermap.org/api)
2. Получите бесплатный API ключ

### 2. Конфигурация API ключа

1. Скопируйте файл `local.properties.template` в `local.properties`:
   ```bash
   cp local.properties.template local.properties
   ```

2. Откройте `local.properties` и замените `your_api_key_here` на ваш API ключ:
   ```properties
   OPENWEATHER_API_KEY=ваш_реальный_api_ключ
   ```

**Важно**: Файл `local.properties` добавлен в `.gitignore` и не будет закоммичен в репозиторий.

## Сборка и запуск

Этот проект использует [Gradle](https://gradle.org/) и Gradle Wrapper.

### Команды Gradle

* `./gradlew build` - собрать приложение
* `./gradlew assembleDebug` - собрать debug APK
* `./gradlew assembleRelease` - собрать release APK
* `./gradlew installDebug` - установить debug версию на подключенное устройство
* `./gradlew clean` - очистить все артефакты сборки

### Запуск из Android Studio

1. Откройте проект в Android Studio
2. Дождитесь синхронизации Gradle
3. Подключите Android устройство или запустите эмулятор
4. Нажмите Run (зеленая кнопка play)

## Структура проекта

```
app/src/main/kotlin/org/example/weatherapp/
├── data/           # Слой данных (API, Repository)
├── domain/         # Бизнес-логика
├── presentation/   # UI слой (Activities, ViewModels)
└── utils/          # Вспомогательные функции
```

## Архитектура

Приложение следует паттерну MVVM:
- **Model**: Данные из API (WeatherRepository, WeatherApiService)
- **View**: UI компоненты (MainActivity)
- **ViewModel**: Управление состоянием UI и бизнес-логикой (WeatherViewModel)

## Зависимости

Все зависимости управляются через version catalog в `gradle/libs.versions.toml`.

Основные библиотеки:
- Retrofit 2.11.0 - HTTP клиент
- Gson 2.11.0 - JSON парсинг
- Kotlin Coroutines 1.10.2 - асинхронность
- AndroidX Lifecycle 2.8.7 - ViewModel и LiveData
- Material Components 1.12.0 - UI компоненты
- Glide 4.16.0 - загрузка изображений