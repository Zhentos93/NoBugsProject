# Анализ распределения тестов между воркерами

## Журнал запуска

```text
Thread ForkJoinPool-1-worker-2: Test started iteration1.ui.adminCanLoginWithCorrectDataTest()
Thread ForkJoinPool-1-worker-1: Test started iteration1.api.[1]    , Password33$, USER, username, [Username cannot be blank, Username must contain only letters, digits, dashes, underscores, and dots]
Thread ForkJoinPool-1-worker-5: Test started iteration1.api.adminCanGenerateAuthTokenTest()
Thread ForkJoinPool-1-worker-7: Test started iteration1.ui.userCanLoginWithCorrectDataTest()
Thread ForkJoinPool-1-worker-5: Test finished iteration1.api.adminCanGenerateAuthTokenTest(), test duration 1093 ms
Thread ForkJoinPool-1-worker-5: Test started iteration1.api.userCanGenerateAuthTokenTest()
Thread ForkJoinPool-1-worker-1: Test finished iteration1.api.[1]    , Password33$, USER, username, [Username cannot be blank, Username must contain only letters, digits, dashes, underscores, and dots], test duration 1837 ms
Thread ForkJoinPool-1-worker-1: Test started iteration1.api.[4] abc%, Password33$, USER, username, [Username must contain only letters, digits, dashes, underscores, and dots]
Thread ForkJoinPool-1-worker-8: Test started iteration1.api.userCanCreateAccountTest()
Thread ForkJoinPool-1-worker-5: Test finished iteration1.api.userCanGenerateAuthTokenTest(), test duration 615 ms
Thread ForkJoinPool-1-worker-5: Test started iteration1.api.adminCanCreateUserWithCorrectData()
Thread ForkJoinPool-1-worker-8: Test finished iteration1.api.userCanCreateAccountTest(), test duration 672 ms
Thread ForkJoinPool-1-worker-8: Test started iteration1.api.[2] ab, Password33$, USER, username, [Username must be between 3 and 15 characters]
Thread ForkJoinPool-1-worker-1: Test finished iteration1.api.[4] abc%, Password33$, USER, username, [Username must contain only letters, digits, dashes, underscores, and dots], test duration 179 ms
Thread ForkJoinPool-1-worker-9: Test started iteration1.api.[3] abc$, Password33$, USER, username, [Username must contain only letters, digits, dashes, underscores, and dots]
Thread ForkJoinPool-1-worker-9: Test finished iteration1.api.[3] abc$, Password33$, USER, username, [Username must contain only letters, digits, dashes, underscores, and dots], test duration 213 ms
Thread ForkJoinPool-1-worker-8: Test finished iteration1.api.[2] ab, Password33$, USER, username, [Username must be between 3 and 15 characters], test duration 233 ms
Thread ForkJoinPool-1-worker-5: Test finished iteration1.api.adminCanCreateUserWithCorrectData(), test duration 339 ms
Thread ForkJoinPool-1-worker-4: Test started iteration1.ui.adminCannotCreateUserWithInvalidDataTest()
Thread ForkJoinPool-1-worker-6: Test started iteration1.ui.adminCanCreateUserTest()
Thread ForkJoinPool-1-worker-2: Test finished iteration1.ui.adminCanLoginWithCorrectDataTest(), test duration 7376 ms
Thread ForkJoinPool-1-worker-3: Test started iteration1.ui.userCanCreateAccountTest()
Thread ForkJoinPool-1-worker-7: Test finished iteration1.ui.userCanLoginWithCorrectDataTest(), test duration 7174 ms
Thread ForkJoinPool-1-worker-3: Test finished iteration1.ui.userCanCreateAccountTest(), test duration 604 ms
Thread ForkJoinPool-1-worker-4: Test finished iteration1.ui.adminCannotCreateUserWithInvalidDataTest(), test duration 1860 ms
Thread ForkJoinPool-1-worker-6: Test finished iteration1.ui.adminCanCreateUserTest(), test duration 3324 ms
```

## Время тестов по воркерам

13 тестовых случаев выполнены на 9 воркерах. Все значения в таблице указаны в миллисекундах.

| Воркер                  | Тест 1                                   | Время 1 (мс) | Тест 2                       | Время 2 (мс) | Тест 3                            | Время 3 (мс) | Суммарное время (мс) |
|-------------------------|------------------------------------------|--------------|------------------------------|--------------|-----------------------------------|--------------|----------------------|
| ForkJoinPool-1-worker-1 | [1]                                      | 1837         | [4] abc%                     | 179          |                                   |              | 2016                 |
| ForkJoinPool-1-worker-2 | adminCanLoginWithCorrectDataTest         | 7376         |                              |              |                                   |              | 7376                 |
| ForkJoinPool-1-worker-3 | userCanCreateAccountTest                 | 604          |                              |              |                                   |              | 604                  |
| ForkJoinPool-1-worker-4 | adminCannotCreateUserWithInvalidDataTest | 1860         |                              |              |                                   |              | 1860                 |
| ForkJoinPool-1-worker-5 | adminCanGenerateAuthTokenTest            | 1093         | userCanGenerateAuthTokenTest | 615          | adminCanCreateUserWithCorrectData | 339          | 2047                 |
| ForkJoinPool-1-worker-6 | adminCanCreateUserTest                   | 3324         |                              |              |                                   |              | 3324                 |
| ForkJoinPool-1-worker-7 | userCanLoginWithCorrectDataTest          | 7174         |                              |              |                                   |              | 7174                 |
| ForkJoinPool-1-worker-8 | userCanCreateAccountTest                 | 672          | [2] ab                       | 233          |                                   |              | 905                  |
| ForkJoinPool-1-worker-9 | [3] abc$                                 | 213          |                              |              |                                   |              | 213                  |

## Итоговое время

- Максимальное время тела одного теста: **7,376 с** (7376 мс).
- Общее время Maven: **11,947 с**.

> 7,376 с — время самого долгого теста по журналу, а не замер длительности всей тестовой фазы. В исходнике это значение было ошибочно подписано как «7376 s»; в заголовке таблицы было указано 8 воркеров вместо 9.

## Вопрос для дальнейшего разбора

> А можно ли еще больше параметризировать, чтобы сократить время тестов?
