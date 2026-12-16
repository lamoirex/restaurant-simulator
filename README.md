# Restaurant Simulator

Лабораторная работа по Java, вариант 4. Многопоточная модель ресторана на основе Producer–Consumer.

Официанты создают заказы и помещают их в ограниченную очередь. Повара разбирают заказы по очереди и делят между собой печи, плиты и грили. После закрытия кухня заканчивает все принятые заказы.

## Работа в команде

| Ветка | Ответственность |
| --- | --- |
| `feature/producer` | Меню, генерация заказов, официанты |
| `feature/consumer` | Повара, оборудование и семафоры |
| `feature/simulation-statistics` | [@lamoirex](https://github.com/lamoirex) · настройки, управление потоками, статистика, отчёт |

Начните свою ветку от актуальной `main`. Общие модели находятся в `src/restaurant/model`, параметры запуска в `config`, интерфейс событий в `statistics`. Согласуйте изменения публичных методов перед слиянием. Для сообщений коммитов используем [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/).

## Проверка общей модели

Нужен JDK 17 или новее. В IntelliJ IDEA отметьте `src` как Sources Root и `tests` как Test Sources Root. Из корня репозитория в Bash можно выполнить

```bash
mkdir -p out
find src tests -name '*.java' > out/sources.txt
javac -encoding UTF-8 -d out @out/sources.txt
java -cp out restaurant.OrderTest
```

Проверка выводит `OrderTest OK`. Полная симуляция станет доступна после реализации всех трёх модулей.
