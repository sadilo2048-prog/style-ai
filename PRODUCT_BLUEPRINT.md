# Style AI — Product Blueprint

## Reference product
Acloset is the primary functional reference for the wardrobe and stylist workflow. We use its publicly described capabilities as inspiration, not its proprietary code, branding, or visual assets. Style AI keeps its own charcoal-and-gold visual identity.

## Product promise
Recommend complete outfits using only garments saved in the user's own wardrobe. Never invent owned items. Clearly distinguish deterministic styling rules from AI-generated advice.

## Core navigation
1. **Today** — occasion, weather, selected anchor item, recommended complete outfits, explanation for each look.
2. **Wardrobe** — photo catalog, category/color/season/style filters, garment details, edit and delete.
3. **Outfits** — saved combinations, outfit builder, calendar / wear log.
4. **Stylist** — conversational assistant grounded in the user's wardrobe.

## Garment record
Each garment should support: image path, category, primary and secondary colors, pattern, season, formality, style tags, warmth, and optional notes. Manual edits must always remain available if automatic recognition is uncertain.

## Styling flows
- **Manual builder:** user chooses one or more anchor items; the app identifies missing compatible categories and offers matching pieces from the wardrobe. It explains color, formality, season, and category compatibility item by item.
- **Wardrobe suggestions:** generate and rank complete combinations from owned items; avoid duplicate categories and incompatible combinations; show multiple alternatives, not only one arbitrary pair.
- **AI Stylist:** image recognition and natural-language styling through a secure backend. Never embed provider API keys in the APK. Until connected, label this feature as unavailable rather than pretending it is AI.
- **Weather and occasion:** recommendations should account for local weather and the selected event once a weather source is connected.
- **Save and calendar:** save looks, mark favorites, and record what was worn.

## Delivery phases
1. Stabilize the manual builder and deterministic outfit-ranking engine using existing wardrobe data.
2. Improve garment metadata and wardrobe filtering without losing existing photos.
3. Add saved outfits and a wear calendar.
4. Add weather-aware recommendations.
5. Connect image recognition and conversational AI through a secure backend, with explicit privacy and cost controls.
6. Add virtual try-on only after the core stylist is reliable.

## Quality rules
- Preserve existing wardrobe photos and backward compatibility with old saved records.
- Never delete or overwrite user wardrobe data during upgrades.
- Every recommendation must identify the actual saved garments used.
- Explain why a combination is recommended and disclose uncertainty.
- Build and verify an APK after each meaningful code change.
