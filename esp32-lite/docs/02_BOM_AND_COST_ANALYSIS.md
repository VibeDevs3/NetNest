# NetNest Lite: Bill of Materials (BOM) & Financial Cost Analysis

> **Target Market:** Bangladesh  
> **Currency Baseline:** Bangladeshi Taka (BDT / ৳) and US Dollar ($) at ৳118 BDT / $1 USD  
> **Production Volume Tiers:** 
> - Prototype / Pilot Batch (100 units)
> - Commercial Production Batch (1,000 units)
> - Scale Batch (5,000 units)

---

## 1. Hardware Bill of Materials (BOM) Breakdown

### 1.1 Model A: NetNest Lite Wi-Fi (The ৳999 Mass Market Edition)

This is the primary mass-market product. It connects to the home router via 2.4 GHz Wi-Fi and is powered via USB.

| Component | Part Description | Sourcing / Vendor | 100 Units (Pilot) | 1,000 Units (Prod) | 5,000 Units (Scale) |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Microcontroller Board** | ESP32-WROOM-32 (NodeMCU / DevKit V1, Dual Core 240MHz, 4MB Flash, Type-C or Micro-USB) | Patuatuly / Nawabpur wholesale or direct Shenzhen (LCSC / Taobao) | ৳280 ($2.37) | ৳235 ($1.99) | ৳205 ($1.73) |
| **Power Cable** | 0.5m USB-A to Type-C / Micro-USB flat cable (plugs directly into router USB) | Local wholesale (Dhaka Sundarban Square) | ৳35 ($0.30) | ৳24 ($0.20) | ৳18 ($0.15) |
| **Enclosure / Casing** | Custom Snap-Fit ABS Plastic Enclosure (with ventilation + NetNest logo emboss) | Local 3D Print (Pilot) / Local Plastic Injection Mold (Scale) | ৳70 ($0.59) | ৳30 ($0.25) | ৳16 ($0.14) |
| **Status Indicator** | 1x 3mm Bi-Color LED (Green/Amber) or onboard WS2812 RGB LED | Embedded on board / local distributor | ৳5 ($0.04) | ৳3 ($0.03) | ৳2 ($0.02) |
| **Packaging & Box** | High-quality branded kraft box (10cm x 10cm x 3cm) + 1-sheet Bangla/English setup guide + QR code sticker | Local printing press (Fakirapool / Arambagh, Dhaka) | ৳40 ($0.34) | ৳22 ($0.19) | ৳15 ($0.13) |
| **Assembly & Flashing** | Automated flashing jig + final QA test + boxing labor | In-house / local technician labor | ৳25 ($0.21) | ৳15 ($0.13) | ৳10 ($0.08) |
| **TOTAL HARDWARE BOM** | | | **৳455 ($3.85)** | **৳329 ($2.79)** | **৳266 ($2.25)** |

---

### 1.2 Model B: NetNest Lite Ethernet Edition (The ৳1,699 Pro-Lite Edition)

For parents whose routers are in metal cabinets or who prefer zero Wi-Fi onboarding (just plug Ethernet cable into router LAN port):

| Component | Part Description | Sourcing | 1,000 Units Cost |
| :--- | :--- | :--- | :--- |
| **Ethernet ESP32 Board** | WT32-ETH01 (ESP32 + LAN8720A 10/100M RJ45 Ethernet built-in) | Direct Shenzhen wholesale | ৳580 ($4.91) |
| **Ethernet Cable** | 0.3m Cat5e RJ45 patch cord | Dhaka Patuatuly | ৳25 ($0.21) |
| **Power Cable & Case** | USB-A power cable + custom injection case | Local injection molding | ৳55 ($0.47) |
| **Packaging & Labor** | Branded packaging + flashing & QA | Local printing & labor | ৳40 ($0.34) |
| **TOTAL ETHERNET BOM** | | | **৳700 ($5.93)** |

---

## 2. Retail Pricing & Profit Margin Analysis

### 2.1 NetNest Lite Wi-Fi Edition Financials

```
[Retail Price: ৳999 BDT ($8.46)]
      │
      ├── Hardware BOM (1,000 unit batch): ৳329 (33.0%)
      ├── Packaging, Manual & QR Code:     ৳22  (2.2%)
      ├── Local Delivery / Logistics:      ৳60  (6.0%) (Inside Dhaka flat)
      ├── Payment Gateway (bKash/Nagad 1.5%): ৳15 (1.5%)
      ├── Marketing / Customer Acquisition: ৳120 (12.0%) (Meta/FB Ads)
      │
      └── NET PROFIT PER UNIT: ৳453 BDT ($3.84 USD) ➔ 45.3% Net Margin!
          (GROSS MARGIN on hardware alone = 67.1%)
```

### 2.2 Pricing Matrix & Bundles:

| Product SKU | Hardware BOM | Retail Price | Gross Profit (BDT) | Gross Margin (%) |
| :--- | :--- | :--- | :--- | :--- |
| **NetNest Lite Wi-Fi** | ৳329 | **৳999 BDT** | **৳670 BDT** | **67.1%** |
| **NetNest Lite + 5V Adapter Bundle** *(for routers without USB port)* | ৳395 | **৳1,199 BDT** | **৳804 BDT** | **67.0%** |
| **NetNest Lite Ethernet Edition** | ৳700 | **৳1,699 BDT** | **৳999 BDT** | **58.8%** |
| **NetNest Pro (Linux Box - Orange Pi Zero 3)** | ৳6,200 | **৳8,999 BDT** | **৳2,799 BDT** | **31.1%** |

---

## 3. Sourcing Strategy in Bangladesh

### 3.1 Local Wholesale (Dhaka) for Fast Prototyping & Pilot (0–200 units):
- **Locations:**
  - **Patuatuly Electronics Market (Old Dhaka):** Best spot for bulk DevKit boards, USB cables, and passives.
  - **Nawabpur Road (Dhaka):** Electrical supplies, power supplies, terminals, and connectors.
  - **Online Domestic Distributors:** TechShopBD, Robotic360, CircuitShooters (convenient for immediate 5–20 unit sample orders).
- **Price Expectation:** ৳280 – ৳330 per ESP32 board in 10–50 piece lots.

### 3.2 Direct Import from Shenzhen for Production (500–5,000 units):
- **Source:** Alibaba / LCSC / Taobao agents (or direct freight forwarders via Chittagong Port or Dhaka Airport Cargo).
- **Shipping Logistics:** Chinese freight forwarder to Dhaka door-to-door (customs cleared) typically costs ৳650 – ৳850 per kg for electronics by air (5–7 days).
- **Price Expectation:** ~$1.65 – $1.85 USD (৳195 – ৳220 BDT) per ESP32 module in 1,000+ quantities.

### 3.3 Enclosure Manufacturing in Bangladesh:
- **Phase 1 (Pilot, 50–100 units):** High-speed FDM/SLA 3D printing in Dhaka (Cost: ~৳70 per case).
- **Phase 2 (Production, 1,000+ units):** Local aluminum injection mold tooling.
  - Molds for small enclosures (70mm x 50mm x 25mm) cost approximately **৳45,000 – ৳70,000 BDT** one-time tooling fee in Dholaikhal / Tejgaon industrial area.
  - Once the mold is cut, per-unit plastic shot cost in ABS or polycarbonate is only **৳15 – ৳25 BDT**!

---

## 4. Sales & Go-To-Market Feasibility in Bangladesh

### Why ৳999 is the Magic Price Point in Bangladesh:
1. **The "Impulse Buy" Psychological Threshold:** 
   In Bangladesh e-commerce (Facebook Commerce, Daraz, Pathao Shop), any tech product priced below ৳1,000 can be paid via cash-on-delivery or bKash balance without requiring family consensus or budget reallocation.
2. **Comparison with Competitors:**
   - Commercial hardware firewalls (Firewalla, Circle Home Plus): Cost $150 – $300 USD (৳18,000 – ৳36,000 BDT) + recurring monthly subscription. Unattainable for 99% of Bangladeshi families.
   - ISP Parental Controls: Most ISPs in Bangladesh offer zero parental controls.
   - NetNest Lite offers a **one-time purchase of ৳999 with ZERO mandatory monthly subscription**, making it an irresistible value proposition.

---

## 5. Risk Assessment & Mitigations

| Risk | Impact | Likelihood | Mitigation Strategy |
| :--- | :--- | :--- | :--- |
| **Component Price Fluctuations** | Medium | Medium | Maintain 2 months of ESP32 buffer stock in Dhaka; lock prices with verified Shenzhen suppliers. |
| **Counterfeit / Defective ESP32 Chips** | High | Low | Source only from authorized Espressif distributors (LCSC / authorized suppliers); implement automated 100% test-fixture flashing. |
| **Router Incompatibility (No USB Port)** | Low | Medium | Offer the ৳1,199 bundle that includes a standard 5V 1A mobile adapter in the box. |
| **Power Surge during Bangladesh Thunderstorms** | Medium | Medium | Incorporate a low-cost TVS diode / PTC resettable fuse on the USB 5V rail (adds ৳6 BDT to BOM). |
