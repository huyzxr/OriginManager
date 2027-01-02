<div align="center">

<img src="art/banner-ru.svg" alt="OriginManager — настройка частот CPU · GPU · шины памяти для vivo / iQOO" width="100%">

🌐 [Tiếng Việt](README.md) · [English](README.en.md) · [中文](README.zh.md) · **Русский**

[![Релиз](https://img.shields.io/github/v/release/huyzxr/OriginManager?style=for-the-badge&color=6A45FF&label=%D0%A0%D0%B5%D0%BB%D0%B8%D0%B7)](https://github.com/huyzxr/OriginManager/releases/latest)
[![Загрузки](https://img.shields.io/github/downloads/huyzxr/OriginManager/total?style=for-the-badge&color=2D6BFF&label=%D0%97%D0%B0%D0%B3%D1%80%D1%83%D0%B7%D0%BA%D0%B8)](https://github.com/huyzxr/OriginManager/releases)
[![Лицензия](https://img.shields.io/github/license/huyzxr/OriginManager?style=for-the-badge&color=B43CF0&label=%D0%9B%D0%B8%D1%86%D0%B5%D0%BD%D0%B7%D0%B8%D1%8F)](LICENSE)
<br>
![Android 12+](https://img.shields.io/badge/Android-12%2B-34C759?style=flat-square&logo=android&logoColor=white)
![Root](https://img.shields.io/badge/Root-SukiSU%20%7C%20KernelSU%20%7C%20Magisk-FF9500?style=flat-square)
![Размер](https://img.shields.io/badge/APK-~6.6%20%D0%9C%D0%91-8E5CFF?style=flat-square)
![UI](https://img.shields.io/badge/UI-Glasmio%20Liquid%20Glass-2D6BFF?style=flat-square)
![Языки](https://img.shields.io/badge/%D0%AF%D0%B7%D1%8B%D0%BA%D0%B8-VI%20%C2%B7%20EN%20%C2%B7%20%E4%B8%AD%20%C2%B7%20RU-30B0C7?style=flat-square)

### [⬇️ Скачать последний APK](https://github.com/huyzxr/OriginManager/releases/latest) · [🌐 Сайт проекта](https://huyzxr.github.io/OriginManager/?lang=ru) · [🧩 Модуль Thermal Killer](https://github.com/huyzxr/vivo-iqoo-thermal-killer)

</div>

---

**OriginManager** — регулятор частот и монитор железа в стиле **iOS 27 Liquid Glass ([Glasmio](https://github.com/NEORUAA/Glasmio))** для смартфонов vivo / iQOO с OriginOS (Snapdragon) и root-доступом. Без рекламы, около **6.6 МБ** (с оптимизированными SF Symbols).

> 📱 Протестировано на **iQOO Z9 Turbo** (Snapdragon 8s Gen 3 · OriginOS · Android 16) с **SukiSU (KernelSU)**.

## ✨ Возможности

| | |
| :--- | :--- |
| 🪟 **Интерфейс Glasmio Liquid Glass** | Стеклянная нижняя панель со сворачиванием при прокрутке, крупные заголовки, ползунки с преломлением, жидкое меню, выбор темы (Система/Светлая/Тёмная), Progressive Blur и снижение прозрачности. |
| 🧠 **CPU по кластерам и GPU** | Малый / большой / Prime-кластер и Adreno GPU: `GlasmioSlider` + `GlasmioBottomSheet`, нагрузка `%` и шкала частоты в реальном времени, предупреждение о высоком минимуме. Автоматически добавляет верхние ступени буста (2803 / 3014 МГц). |
| 🎛️ **Быстрые профили** | 4 пресета в одно касание (**Эконом · Баланс · Игры · Макс**) + сохранение собственных профилей. Всплывающая стеклянная панель **Применить** при несохранённых изменениях. |
| 📊 **Монитор и графики 60с** | 4 цветовые температуры (CPU · GPU · корпус · батарея), мощность батареи (`Вт` / `мА` / `В`), 3 графика за 60 секунд на чистом Canvas, данные SoC / ОЗУ / uptime. |
| 🪟 **Плавающий HUD поверх игр** | Компактный перетаскиваемый оверлей с температурами, ваттами, нагрузкой и частотами; двойное нажатие переключает **Компактный ↔ Подробный**. |
| ⚡ **Шина памяти и Thermal Killer** | Частоты DDR · LLCC · L3, фиксация на максимуме и быстрое переключение режимов Thermal Killer (**🎮 Игры / 🔋 Экономия**) прямо в приложении. |
| ✅ **Безопасное применение** | Перечитывает значения после записи и сообщает, если система ограничила частоту; кнопка **Сброс** снова открывает весь диапазон. |
| 🌐 **4 языка · Светлая/тёмная** | Tiếng Việt · English · 中文 · Русский (переключение кнопкой 🌐), системная тема и прямая загрузка обновлений APK с GitHub. |

## 📸 Скриншоты

<p align="center"><img src="art/showcase.png" alt="Интерфейс OriginManager" width="860"></p>

<table align="center">
  <tr>
    <td align="center"><img src="art/screenshots/cpu.jpg" width="270" alt="CPU"><br><sub><b>CPU по кластерам · живые температуры</b></sub></td>
    <td align="center"><img src="art/screenshots/gpu-bus.jpg" width="270" alt="GPU и шина памяти"><br><sub><b>GPU · шина памяти · Применить</b></sub></td>
  </tr>
</table>

## 🧩 Лучше всего работает с модулем Thermal Killer

Используйте OriginManager вместе с модулем **[vivo/iQOO Thermal Killer](https://github.com/huyzxr/vivo-iqoo-thermal-killer)** (v2.9.14+):

| Без модуля | С модулем |
| :--- | :--- |
| Частоты применяются, но vivo (PEM, FAS, thermal…) может вернуть их обратно | Модуль отключает троттлинг vivo и **точно удерживает выбранные вами частоты** |
| Сбрасывается после перезагрузки | Автоматически применяется снова после повторного root |
| Фиксация шины действует только до перезагрузки | Фиксация шины удерживается модулем и **снимается при выключенном экране** и в режиме 🔋 «Экономия» |

Нажмите **Применить** → приложение передаёт именно выбранные вами значения в модуль (`service.sh --save-clocks`), поэтому временный буст касаний vivo никогда не сохраняется по ошибке.

## 📥 Установка

1. Скачайте **`OriginManager-vX.Y.apk`** из раздела [Releases](https://github.com/huyzxr/OriginManager/releases/latest) и установите как обычное приложение.
2. Откройте **SukiSU / KernelSU / Magisk → Суперпользователь** → выдайте root-доступ для **OriginManager**.
3. Откройте приложение. Если появится *Нет root-доступа*, нажмите **Повторить**.

## ❓ Часто задаваемые вопросы

<details>
<summary><b>Приложение разгоняет чип выше его пределов?</b></summary>

Нет. Таблица частот поступает из прошивки Qualcomm; её верхняя ступень — штатный предел чипа. Приложение лишь позволяет выбирать внутри этого диапазона и не даёт системе занижать частоту. Для разгона выше предела требуется кастомное ядро (разблокированный загрузчик).
</details>

<details>
<summary><b>Это безопасно? Что произойдёт после перезагрузки?</b></summary>

Все изменения хранятся только в ОЗУ (`/sys`) и не записываются в системные разделы. После перезагрузки всё возвращается к стандартным настройкам — если только их не удерживает модуль Thermal Killer.
</details>

<details>
<summary><b>Фиксация Минимум = Максимум сильно расходует батарею?</b></summary>

Да. CPU и GPU работают на полной мощности даже в простое, из-за чего смартфон сильнее греется и быстрее разряжается. Для повседневного использования лучше оставлять минимум низким; в модуле есть быстрое переключение 🎮 «Игры» / 🔋 «Экономия».
</details>

<details>
<summary><b>Приложение пишет «Модуль Thermal Killer … устарел»?</b></summary>

Для сохранения частот и фиксации шины в модуле требуется **v2.9.14 или новее**. Со старой версией приложение всё равно применяет частоты напрямую, но модуль может откатить их. Скачайте обновление в [релизах Thermal Killer](https://github.com/huyzxr/vivo-iqoo-thermal-killer/releases/latest) или нажмите «Обновить» в менеджере root.
</details>

<details>
<summary><b>Приложение собирает какие-нибудь данные?</b></summary>

Нет. Оно обращается только к публичному API GitHub, чтобы загрузить аватар, профиль автора и последний релиз.
</details>

## 🛠️ Сборка из исходников

Требуется JDK 17+ (или 21) и Android SDK (platform 37.2, build-tools 36):

```sh
git clone https://github.com/huyzxr/OriginManager.git
cd OriginManager
./build.sh          # → dist/OriginManager-vX.Y.apk
```

<sub>Конвейер сборки: <code>./gradlew :app:assembleRelease</code> → <code>scripts/prune_sfcompose.py</code> (обрезка неиспользуемых SF Symbols и выравнивание 16 КБ) → <code>apksigner</code>. При первом запуске <code>build.sh</code> автоматически создаст ключ подписи в <code>keystore/</code> (добавлено в <code>.gitignore</code>).</sub>

## 👤 Автор

<table>
  <tr>
    <td><a href="https://github.com/huyzxr"><img src="https://github.com/huyzxr.png?size=160" width="80" alt="huyzxr"></a></td>
    <td><b><a href="https://github.com/huyzxr">@huyzxr</a></b><br>OriginManager · <a href="https://github.com/huyzxr/vivo-iqoo-thermal-killer">vivo/iQOO Thermal Killer</a></td>
  </tr>
</table>

Если проект оказался полезным, поставьте ему ⭐!

## 📄 Лицензия

Распространяется под лицензией [MIT](LICENSE).
