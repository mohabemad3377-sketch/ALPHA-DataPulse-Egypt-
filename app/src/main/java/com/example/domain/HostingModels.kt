package com.example.domain

import kotlin.math.roundToInt

enum class AppLanguage {
    AR, EN
}

enum class VipAccentTheme(val label: BiText, val jsKey: String) {
    CYAN(BiText("سماوي بلس", "Pulse Cyan"), "cyan"),
    EMERALD(BiText("زمردي فاخر", "Imperial Emerald"), "emerald"),
    GOLD(BiText("ذهبي سيادي", "Sovereign Gold"), "gold")
}

data class BiText(val ar: String, val en: String) {
    fun get(lang: AppLanguage): String = if (lang == AppLanguage.AR) ar else en
}

enum class AudienceSegment(val label: BiText) {
    ALL(BiText("الكل", "All")),
    ENTERPRISE(BiText("الشركات والمؤسسات", "Global Enterprises")),
    FREELANCER(BiText("الفريلانسرز", "Freelancers")),
    INDIVIDUAL(BiText("الأفراد", "Individuals"))
}

data class HostingPlan(
    val id: String,
    val name: BiText,
    val tagline: BiText,
    val segment: AudienceSegment,
    val monthlyPriceUsd: Int,
    val cpuCores: String,
    val ramGb: String,
    val storageNvme: String,
    val bandwidth: String,
    val slaPercent: String,
    val badge: BiText,
    val highlights: List<BiText>,
    val isFlagship: Boolean = false
)

data class DataCenterNode(
    val code: String,
    val city: BiText,
    val region: BiText,
    val latencyMs: Int,
    val uptime: String,
    val lat: Float,
    val lon: Float
)

enum class ServiceRoute {
    PLANS, TELEMETRY, VAULT, KYC, PORTAL
}

data class DopamineServiceItem(
    val id: String,
    val title: BiText,
    val description: BiText,
    val tag: BiText,
    val metric: String,
    val route: ServiceRoute
)

data class TechArchitectureItem(
    val id: String,
    val title: BiText,
    val metric: String,
    val description: BiText
)

data class CustomCostEstimate(
    val vCpu: Int,
    val ramGb: Int,
    val nvmeGb: Int,
    val ddosShield: Boolean,
    val antiTamperSeal: Boolean,
    val monthlyUsd: Int,
    val annualUsd: Int,
    val recommendedTier: BiText
)

object HostingCatalog {

    fun estimateCustomCluster(
        vCpu: Int,
        ramGb: Int,
        nvmeGb: Int,
        ddosShield: Boolean,
        antiTamperSeal: Boolean
    ): CustomCostEstimate {
        val cpuCost = vCpu * 2.75
        val ramCost = ramGb * 0.85
        val diskCost = (nvmeGb / 50.0) * 1.4
        val shieldCost = if (ddosShield) 18.0 else 0.0
        val sealCost = if (antiTamperSeal) 7.0 else 0.0
        val monthly = (cpuCost + ramCost + diskCost + shieldCost + sealCost).roundToInt().coerceAtLeast(6)
        val annual = monthly * 10 // 2 months complimentary

        val recommended = when {
            vCpu >= 24 || ramGb >= 96 -> BiText("فئة النخبة الدولية للمؤسسات", "International Enterprise Tier")
            vCpu >= 12 || ramGb >= 32 -> BiText("سحابة دوبامين العالمية للشركات", "Global Business Cloud Tier")
            vCpu >= 6 || ramGb >= 12 -> BiText("استوديو دوبامين للمستقلين والمطورين", "Freelancer & Agency Pro Tier")
            else -> BiText("سحابة دوبامين السريعة للأفراد", "Personal & Creator Velocity Tier")
        }

        return CustomCostEstimate(
            vCpu = vCpu,
            ramGb = ramGb,
            nvmeGb = nvmeGb,
            ddosShield = ddosShield,
            antiTamperSeal = antiTamperSeal,
            monthlyUsd = monthly,
            annualUsd = annual,
            recommendedTier = recommended
        )
    }

    val plans: List<HostingPlan> = listOf(
        HostingPlan(
            id = "ent_international_flagship",
            name = BiText("باقة النخبة الدولية السيادية", "Dopamine International Sovereign Flagship"),
            tagline = BiText("مصممة لجذب المنظمات الدولية والبنوك والمؤسسات العابرة للقارات", "Flagship tier built for international organizations, fintech & global institutions"),
            segment = AudienceSegment.ENTERPRISE,
            monthlyPriceUsd = 349,
            cpuCores = "64 vCPU",
            ramGb = "256 GB ECC",
            storageNvme = "8 TB Gen5 NVMe",
            bandwidth = "100 Gbps Anycast",
            slaPercent = "99.999%",
            badge = BiText("الاختيار الدولي الفاخر", "International Flagship"),
            highlights = listOf(
                BiText("نشر متعدد القارات (القاهرة + فرانكفورت + نيويورك + طوكيو)", "Multi-continent active-active mesh (Cairo, Frankfurt, NY & Tokyo)"),
                BiText("وحدة HSM وتوثيق SHA-256 فوري لكل معاملة ووثيقة", "Dedicated HSM & instant SHA-256 anti-tamper ledger"),
                BiText("فريق هندسي مخصص VIP وزمن استجابة أقل من 5 دقائق", "24/7 VIP SRE concierge (< 5 min SLA response)")
            ),
            isFlagship = true
        ),
        HostingPlan(
            id = "ent_sovereign",
            name = BiText("عنقود دوبامين السيادي", "Dopamine Sovereign Cluster"),
            tagline = BiText("بنية سحابية مخصصة للمؤسسات العالمية والشركات الكبرى", "Dedicated multi-region cluster for global enterprises"),
            segment = AudienceSegment.ENTERPRISE,
            monthlyPriceUsd = 189,
            cpuCores = "32 vCPU",
            ramGb = "128 GB ECC",
            storageNvme = "4 TB NVMe RAID",
            bandwidth = "40 Gbps Unmetered",
            slaPercent = "99.999%",
            badge = BiText("مؤسسات عالمية", "Enterprise"),
            highlights = listOf(
                BiText("حماية Anti-DDoS حتى 2.5 Tbps", "2.5 Tbps Anycast Anti-DDoS Shield"),
                BiText("ختم زمني مشفر لمنع التلاعب بالوثائق", "Cryptographic anti-tamper timestamp sealing"),
                BiText("نسخ احتياطي جغرافي فوري القاهرة - فرانكفورت", "Cairo + Frankfurt instant geo-replication")
            )
        ),
        HostingPlan(
            id = "ent_global_cloud",
            name = BiText("سحابة دوبامين العالمية", "Dopamine Global Cloud"),
            tagline = BiText("توسع تلقائي عالي التوافر للشركات والمؤسسات", "Auto-scaling high-availability enterprise cloud"),
            segment = AudienceSegment.ENTERPRISE,
            monthlyPriceUsd = 79,
            cpuCores = "16 vCPU",
            ramGb = "64 GB DDR5",
            storageNvme = "1.5 TB Gen5 NVMe",
            bandwidth = "20 Gbps Global Edge",
            slaPercent = "99.99%",
            badge = BiText("الأكثر طلباً للشركات", "Enterprise Choice"),
            highlights = listOf(
                BiText("توزيع أحمال عالمي مع CDN متكامل", "Global load balancing + Edge CDN"),
                BiText("لوحة توثيق وإدارة حقوق النشر الرقمية", "Digital copyright & audit compliance ledger"),
                BiText("دعم هندسي مخصص 24/7", "24/7 dedicated SRE engineering desk")
            )
        ),
        HostingPlan(
            id = "free_studio_pro",
            name = BiText("استوديو دوبامين للمستقلين VIP", "Dopamine Studio Pro VIP"),
            tagline = BiText("مصممة للفريلانسرز ووكالات البرمجة والتصميم العالمية", "Built for top freelancers, developers & digital agencies"),
            segment = AudienceSegment.FREELANCER,
            monthlyPriceUsd = 19,
            cpuCores = "6 vCPU",
            ramGb = "16 GB DDR5",
            storageNvme = "250 GB NVMe",
            bandwidth = "10 TB Premium",
            slaPercent = "99.95%",
            badge = BiText("الأكثر مبيعاً للمستقلين", "Best Seller • Freelancer"),
            highlights = listOf(
                BiText("استضافة حتى 25 مشروع وعميل مستقل", "Host up to 25 client projects & staging apps"),
                BiText("توثيق تسليم المشاريع بختم AboYoussefJokerEgypt 7.7", "Client delivery sealed with timestamp proof"),
                BiText("نشر فوري عبر Git و Docker و Node.js", "Instant Git, Docker & Node.js deployments")
            ),
            isFlagship = true
        ),
        HostingPlan(
            id = "free_dev_pulse",
            name = BiText("دوبامين DevPulse API", "Dopamine DevPulse API"),
            tagline = BiText("حاويات سريعة وتوزيع إلكتروني للتطبيقات والمواقع", "High-speed containers & electronic distribution hub"),
            segment = AudienceSegment.FREELANCER,
            monthlyPriceUsd = 29,
            cpuCores = "8 vCPU",
            ramGb = "24 GB DDR5",
            storageNvme = "400 GB NVMe",
            bandwidth = "15 TB Edge",
            slaPercent = "99.98%",
            badge = BiText("مطورين وتطبيقات", "App & Web Dev"),
            highlights = listOf(
                BiText("قواعد بيانات مُدارة + Redis مدمج", "Managed PostgreSQL + integrated Redis"),
                BiText("حماية الملفات الموزعة إلكترونياً ببصمة SHA-256", "Electronic distribution SHA-256 integrity"),
                BiText("شهادات SSL تلقائية ونطاقات فرعية غير محدودة", "Auto SSL & unlimited staging subdomains")
            )
        ),
        HostingPlan(
            id = "ind_solo_cloud",
            name = BiText("سحابة دوبامين الفردية", "Dopamine Solo Cloud"),
            tagline = BiText("استضافة سريعة وموثوقة للأفراد والمواقع الشخصية", "Fast & reliable hosting for personal websites & blogs"),
            segment = AudienceSegment.INDIVIDUAL,
            monthlyPriceUsd = 6,
            cpuCores = "2 vCPU",
            ramGb = "4 GB RAM",
            storageNvme = "60 GB NVMe",
            bandwidth = "3 TB Bandwidth",
            slaPercent = "99.9%",
            badge = BiText("أفراد", "Personal"),
            highlights = listOf(
                BiText("تثبيت ووردبريس ومواقع السيرة الذاتية بضغطة زر", "1-Click WordPress & portfolio launcher"),
                BiText("شهادة SSL مجانية وحماية من الاختراق", "Free SSL + automated malware shield"),
                BiText("توثيق ملكية الموقع بتاريخ ووقت معتمد", "Verified site ownership timestamp record")
            )
        ),
        HostingPlan(
            id = "ind_creator_vault",
            name = BiText("خزنة دوبامين لصناع المحتوى", "Dopamine Creator Vault"),
            tagline = BiText("للأفراد والمبدعين لتوزيع المحتوى وحفظ الحقوق", "For creators to distribute digital work with copyright proof"),
            segment = AudienceSegment.INDIVIDUAL,
            monthlyPriceUsd = 11,
            cpuCores = "4 vCPU",
            ramGb = "8 GB RAM",
            storageNvme = "120 GB NVMe",
            bandwidth = "6 TB Edge CDN",
            slaPercent = "99.95%",
            badge = BiText("الأفضل للمبدعين", "Creator Flagship"),
            highlights = listOf(
                BiText("بوابة توزيع إلكتروني سريعة للملفات الرقمية", "Fast electronic distribution portal"),
                BiText("ختم حقوق نشر رسمي لكل إصدار وملف", "Official copyright seal per release"),
                BiText("نسخ احتياطي يومي مشفر", "Encrypted daily snapshots")
            ),
            isFlagship = true
        )
    )

    val techArchitecture: List<TechArchitectureItem> = listOf(
        TechArchitectureItem(
            id = "tech_nvme",
            title = BiText("أقراص Gen5 PCIe NVMe RAID-10", "Gen5 PCIe NVMe RAID-10"),
            metric = "14.5 GB/s",
            description = BiText("قراءة وكتابة فائقة السرعة للمواقع وقواعد البيانات الضخمة بدون عنق زجاجة.", "Ultra-high IOPS throughput for mission-critical enterprise workloads.")
        ),
        TechArchitectureItem(
            id = "tech_microvm",
            title = BiText("عزل Firecracker MicroVMs + Kubernetes", "Firecracker MicroVMs & K8s"),
            metric = "< 125 ms",
            description = BiText("إقلاع فوري وعزل أمني على مستوى النواة لكل عميل ومؤسسة.", "Hardware-grade tenant isolation with sub-second container orchestration.")
        ),
        TechArchitectureItem(
            id = "tech_http3",
            title = BiText("بروتوكول HTTP/3 QUIC + Edge CDN", "HTTP/3 QUIC Global Edge"),
            metric = "2.5 Tbps",
            description = BiText("تسريع التوزيع الإلكتروني وحماية فورية ضد هجمات حجب الخدمة DDoS.", "Zero-RTT edge acceleration paired with 2.5 Tbps Anycast mitigation.")
        ),
        TechArchitectureItem(
            id = "tech_crypto",
            title = BiText("توثيق SHA-256 وحفظ الحقوق الفوري", "SHA-256 & Time-Sync Sealing"),
            metric = "256-bit",
            description = BiText("بنية Jetpack Compose M3 وخزنة مشفرة مرتبطة بتوقيت القاهرة وUTC.", "Deterministic SHA-256 ledger synchronized to Cairo & UTC atomic time.")
        )
    )

    val nodes: List<DataCenterNode> = listOf(
        DataCenterNode("EG-CAI-01", BiText("القاهرة — النواة الرئيسية", "Cairo — Core IX"), BiText("مصر", "Egypt"), 8, "99.999%", 30.04f, 31.24f),
        DataCenterNode("DE-FRA-01", BiText("فرانكفورت — العقدة الأوروبية", "Frankfurt — EU Core"), BiText("ألمانيا", "Germany"), 34, "99.999%", 50.11f, 8.68f),
        DataCenterNode("US-NYC-01", BiText("نيويورك — البوابة الأمريكية", "New York — Americas Hub"), BiText("الولايات المتحدة", "USA"), 82, "99.995%", 40.71f, -74.01f),
        DataCenterNode("JP-TYO-01", BiText("طوكيو — العقدة الآسيوية", "Tokyo — APAC Edge"), BiText("اليابان", "Japan"), 118, "99.995%", 35.68f, 139.69f)
    )

    val services: List<DopamineServiceItem> = listOf(
        DopamineServiceItem(
            id = "srv_vps",
            title = BiText("خوادم دوبامين السحابية NVMe وحاسبة الفواتير", "Dopamine NVMe Cloud VPS & Tax Calculator"),
            description = BiText(
                "بنية حوسبة Gen5 NVMe بزمن استجابة منخفض من القاهرة للعالم مع حاسبة تفاعلية وفواتير PDF ضريبية مختومة.",
                "Low-latency Gen5 NVMe compute from Cairo to the world with interactive cost estimator & signed PDF tax invoices."
            ),
            tag = BiText("استضافة وفوترة", "Cloud & Billing"),
            metric = "64 vCPU • PDF",
            route = ServiceRoute.PLANS
        ),
        DopamineServiceItem(
            id = "srv_web_arch",
            title = BiText("هندسة المواقع الفاخرة وترويسات الأمان A+", "Luxury Web Architecture & A+ Hardening"),
            description = BiText(
                "تصميم Bento و Headless فائق السرعة عبر HTTP/3 ومولد ترويسات CSP و HSTS Preload لإغلاق الثغرات.",
                "Unlimited luxury Bento/Headless architecture on HTTP/3 with automated HSTS/CSP A+ security generator."
            ),
            tag = BiText("تصميم وأمان الويب", "Web & A+ CSP"),
            metric = "HTTP/3 • A+",
            route = ServiceRoute.PORTAL
        ),
        DopamineServiceItem(
            id = "srv_copyright",
            title = BiText("خزنة التوثيق ومنع التلاعب PQC + SHA-256", "Hybrid PQC-WOTS512 & SHA-256 Copyright Vault"),
            description = BiText(
                "ختم زمني رسمي بتوقيع مقاوم للكم و SHA-256 متزامن مع توقيت القاهرة و UTC وإيصالات موقعة لـ AboYoussefJokerEgypt 7.7.",
                "Quantum-resistant WOTS+-512 & SHA-256 timestamping synced to Cairo & UTC atomic time with signed receipts."
            ),
            tag = BiText("توثيق مقاوم للكم", "PQC Anti-Tamper"),
            metric = "WOTS+ • EET",
            route = ServiceRoute.VAULT
        ),
        DopamineServiceItem(
            id = "srv_ssl_dns",
            title = BiText("فاحص شهادات SSL المباشر وانتشار DNS", "Live SSL X.509 & DoH Propagation Inspector"),
            description = BiText(
                "تحليل حي لمصافحة TLSv1.3 وبصمة الشهادات وتوافق سجلات A / AAAA / MX / NS / TXT عبر Cloudflare و Google و Quad9.",
                "Live TLSv1.3 X.509 handshake inspection paired with Cloudflare, Google & Quad9 DoH propagation consensus."
            ),
            tag = BiText("فحص SSL و DNS", "TLS & DoH"),
            metric = "TLS 1.3 • DoH",
            route = ServiceRoute.TELEMETRY
        ),
        DopamineServiceItem(
            id = "srv_anycast",
            title = BiText("خريطة Anycast العالمية ومحاكي تحويل DNS", "Global Anycast 60s Telemetry & Failover"),
            description = BiText(
                "مراقبة 4 مراكز بيانات بمخطط تذبذب 60 ثانية وطرفية فحص مباشر ومحاكاة تحويل المسارات عند الأعطال.",
                "Monitor 4 global datacenters with 60s jitter chart, live ping terminal & instant Anycast failover routing."
            ),
            tag = BiText("القياس والمحاكاة", "Edge Telemetry"),
            metric = "4 Nodes • 60s",
            route = ServiceRoute.TELEMETRY
        ),
        DopamineServiceItem(
            id = "srv_member_kyc",
            title = BiText("بوابة تسجيل الأعضاء وتوثيق الهوية الوطنية للمطورين", "Member Onboarding, National ID KYC & Dev Review"),
            description = BiText(
                "تقديم طلبات العضوية الجديدة مع رفع صور الهوية الوطنية وبصمتها التشفيرية ومراجعتها واعتمادها داخل لوحة المطورين.",
                "Collect new member applications with Front/Back National ID photos, SHA-256 media seals & live developer approval."
            ),
            tag = BiText("العضوية و KYC", "Member KYC"),
            metric = "KYC • PhotoID",
            route = ServiceRoute.KYC
        ),
        DopamineServiceItem(
            id = "srv_privacy_api",
            title = BiText("درع الخصوصية الصفرية ومفاتيح AES-256 المؤسسية", "Zero-Tracker Privacy Shield & AES-256 Webhooks"),
            description = BiText(
                "حماية لقطات الشاشة وتخزين Keystore AES-256 لمفاتيح API وتدقيق ترويسات المواقع وتشخيص الصيانة السحابية.",
                "Hardware-backed AES-256 credential store, FLAG_SECURE screen lock, live security auditor & cloud diagnostics."
            ),
            tag = BiText("خصوصية و API", "Privacy & API"),
            metric = "AES-256 • HMAC",
            route = ServiceRoute.VAULT
        )
    )
}
