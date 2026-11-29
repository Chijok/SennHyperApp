# Sennheiser Hyper Island (v1.3.0)

Android-додаток для смартфонів Xiaomi з **HyperOS 2 / HyperOS 3**, який автоматично показує рівень заряду та перемикає ANC навушників **Sennheiser** у **Hyper Island**.

## Що нового у v1.3.0

- **Колір заряду Sennheiser Blue**: перемикач між динамічним кольором (зелений / жовтий / червоний) та фірмовим синім як у **Sennheiser Smart Control** (`#1D8CFF`).
- **Візуальний вибір стилю острова**: замість текстових описів — інтерактивні міні-картки Hyper Island із живим прев'ю кожного з 3 стилів та мініатюрами моделей.
- **Реальне перемикання ANC по Bluetooth**: оновлено протокол `SennheiserAncController` на підтверджений Sennheiser GAIA v3 RFCOMM UUID (`a2129ff3-081b-4c45-8afe-469d9c4842ec`), vendor `0x0495` та команди `0x1A05` (ANC on/off) + `0x1A03` (Transparency 0% / 100%), плюс додано `actionIntent` URI для гарантованого спрацювання кнопок у розгорнутому Hyper Island.
