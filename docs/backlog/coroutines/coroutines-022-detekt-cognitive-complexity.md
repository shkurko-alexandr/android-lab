# detekt CognitiveComplexMethod

- Дата: 2026-10-31
- Источник: /tech-review arch core-engine
- Область: build-logic/detekt.yml
- Версия: CRL 0.38.1
- Влияние: 1 — дублирует цикломатическую сложность (оценка Claude)
- Уверенность: 2 (оценка Claude)
- Сложность: M
- Группа: Техдолг

## Детали
Не включено: 11 функций сложнее 15 по когнитивной мере — разбор кода (`:code-extractor`), часть Composable.
Дублирует `CyclomaticComplexMethod`, но строже к вложенности — включать вместе с разбором этих функций.
`PropertyUsedBeforeDeclaration` не включаем: спорит с правилом «сверху вниз».
