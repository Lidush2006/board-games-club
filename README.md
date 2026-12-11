# Информационно-справочная система клуба настольных игр

Курсовой проект по дисциплине **«Современные технологии программирования»**,
Финансовый университет при Правительстве РФ.

**Автор:** Курбонов Алидоншо · **Группа:** ТРПО24-1 · **Факультет:** ИТиАБД

> HTML здесь — только шаблоны (Thymeleaf), вся бизнес-логика на Java
> (Spring Boot + Hibernate). Чисто статический HTML не используется.

## Технологический стек

| Слой | Технология |
|------|-----------|
| Язык | Java 17 |
| Фреймворк | Spring Boot 3.2.5 (Spring Web MVC, Spring Data JPA, Spring Security) |
| ORM | Hibernate (через Spring Data JPA) |
| База данных | PostgreSQL 14+ |
| Шаблонизатор | Thymeleaf + thymeleaf-extras-springsecurity6 |
| Сборка | Maven |
| API | Jakarta EE 10 (jakarta.\*, без устаревшего javax.\*) |

## Архитектура (трёхзвенная)

```
Слой клиента (Thymeleaf HTML)
        │  HTTP
Слой сервера (Контроллеры → Сервисы)
        │  вызовы методов
Слой данных (Репозитории JPA → PostgreSQL)
```

## Структура проекта

```
board-games-club/
├── pom.xml                                    зависимости и сборка
├── sql/
│   ├── schema.sql                             схема БД (PostgreSQL)
│   └── data.sql                               начальные данные
├── docs/
│   ├── ПЗ_Курсовой_проект.docx                пояснительная записка
│   └── ER-diagram.png                         ER-диаграмма БД
└── src/main/
    ├── java/ru/fa/boardgames/
    │   ├── BoardGamesClubApplication.java     точка входа
    │   ├── config/                            SecurityConfig, UserDetailsService
    │   ├── controller/                        веб-контроллеры
    │   ├── dto/                               объекты передачи данных
    │   ├── entity/                            JPA-сущности + перечисления
    │   ├── exception/                         глобальный обработчик ошибок
    │   ├── repository/                        Spring Data JPA репозитории
    │   └── service/                           бизнес-логика
    └── resources/
        ├── application.properties             конфигурация
        ├── static/css/style.css               стили
        └── templates/                         Thymeleaf-шаблоны
```

## Функционал

- **Регистрация и авторизация** (Spring Security, BCrypt-хэширование паролей)
- **Разделение ролей**: ADMIN (полный доступ) и PLAYER (просмотр + запись на сессии)
- **Каталог игр**: таблица с поиском (по названию/издателю) и сортировкой (по названию, количеству игроков, времени партии)
- **CRUD игр**: добавление, редактирование, удаление (только ADMIN)
- **Игровые сессии**: запись игрока на сессию, просмотр своих сессий, отмена
- **Статистика**: общее число игр, пользователей, сессий + топ-5 популярных игр (CSS-гистограмма)
- **Страница «Об авторе»**: ФИО, группа, описание опыта
- **Безопасность**: защита от SQL-инъекций (Hibernate + параметризованные запросы), защита от XSS (экранирование Thymeleaf `th:text`), глобальный обработчик ошибок

## Запуск

### Предварительные требования
- JDK 17+
- Maven 3.8+
- PostgreSQL 14+

### Шаги

1. **Создать базу данных:**
   ```bash
   psql -U postgres -c "CREATE DATABASE board_games_club;"
   ```

2. **Применить схему и начальные данные:**
   ```bash
   psql -U postgres -d board_games_club -f sql/schema.sql
   psql -U postgres -d board_games_club -f sql/data.sql
   ```

3. **Настроить подключение** в `src/main/resources/application.properties`
   (при необходимости изменить `username`/`password`).

4. **Запустить приложение:**
   ```bash
   mvn spring-boot:run
   ```
   либо собрать и запустить JAR:
   ```bash
   mvn clean package
   java -jar target/board-games-club-1.0.0.jar
   ```

5. **Открыть в браузере:** http://localhost:8080

### Быстрый запуск без PostgreSQL (профиль `h2`)

Для проверки/демонстрации без установки PostgreSQL используется встроенная
СУБД H2 (в памяти). Схема создаётся Hibernate из сущностей, демонстрационные
данные загружаются классом `DataSeeder` (3 пользователя, 12 игр, 12 сессий).
Основная конфигурация (PostgreSQL) при этом не затрагивается.

```bash
mvn clean package -DskipTests
java -jar target/board-games-club-1.0.0.jar --spring.profiles.active=h2
```

 либо:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

Открыть: http://localhost:8080

> Профиль `h2` предназначен для быстрого запуска и демонстрации.
> Для сдачи курсовой работы используется основной профиль с PostgreSQL
> (см. раздел выше).

### Скриншоты

Скриншоты работы приложения находятся в `docs/screenshots/`
(`01-login.png` … `08-error.png`, `app-mobile-real.png`).

### Тестовые учётные данные

| Роль | Логин | Пароль |
|------|-------|--------|
| Администратор | `admin` | `admin123` |
| Игрок | `player1` | `player123` |
| Игрок | `player2` | `player123` |

> Пароли в `sql/data.sql` хранятся в виде BCrypt-хэшей.
> Хэши в файле соответствуют указанным открытым паролям.
