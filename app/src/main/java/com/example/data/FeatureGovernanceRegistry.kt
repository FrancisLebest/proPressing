package com.example.data

/**
 * Centralized 610-feature RBAC/ABAC governance catalog for GESTION PRO AFRICA — Pressing Pro:
 * - 170 Super-Admin features (SA01..SA170, 10 modules)
 * - 340 Admin Pressing features (AP01..AP340, 17 modules)
 * - 100 Gestionnaire Pressing features (GP01..GP100, 8 modules)
 * Plus the 20 mandatory RBAC/ABAC security validation checks.
 */
enum class GovernanceScope(val labelFr: String) {
    PLATFORM("PLATFORM — SaaS global"),
    ORGANIZATION("ORGANIZATION — Entreprise"),
    BRANCH("BRANCH — Agence autorisée"),
    ASSIGNED("ASSIGNED — Tâches assignées"),
    OWN("OWN — Personnel")
}

data class GovernedFeatureEntry(
    val id: String,
    val titleFr: String,
    val moduleFr: String,
    val roleTier: SystemRoleTier,
    val permissionCode: String,
    val scope: GovernanceScope,
    val screenRoute: String,
    val backendCollection: String,
    val securityRule: String
)

data class SecurityChecklistEntry(
    val code: String,
    val requirementFr: String,
    val verifiedByTest: String,
    val verified: Boolean = true
)

object FeatureGovernanceRegistry {

    private data class ModuleSeed(
        val prefix: String,
        val startIndex: Int,
        val roleTier: SystemRoleTier,
        val moduleFr: String,
        val permissionCode: String,
        val scope: GovernanceScope,
        val screenRoute: String,
        val backendCollection: String,
        val securityRule: String,
        val titles: List<String>
    )

    private fun buildModule(seed: ModuleSeed): List<GovernedFeatureEntry> =
        seed.titles.mapIndexed { offset, title ->
            val number = seed.startIndex + offset
            val formatted = if (number < 10) "0$number" else "$number"
            GovernedFeatureEntry(
                id = "${seed.prefix}$formatted",
                titleFr = title,
                moduleFr = seed.moduleFr,
                roleTier = seed.roleTier,
                permissionCode = seed.permissionCode,
                scope = seed.scope,
                screenRoute = seed.screenRoute,
                backendCollection = seed.backendCollection,
                securityRule = seed.securityRule
            )
        }

    val superAdminFeatures: List<GovernedFeatureEntry> by lazy {
        listOf(
            ModuleSeed(
                prefix = "SA", startIndex = 1, roleTier = SystemRoleTier.SUPER_ADMIN,
                moduleFr = "2.1 Tableau de bord général", permissionCode = "saas.dashboard.view",
                scope = GovernanceScope.PLATFORM, screenRoute = "saas_admin",
                backendCollection = "platformAnalytics", securityRule = "PLATFORM + MFA + DENY_BY_DEFAULT",
                titles = listOf(
                    "Nombre total d'entreprises inscrites", "Nombre d'entreprises actives",
                    "Nombre d'entreprises suspendues", "Nombre d'entreprises en période d'essai",
                    "Nombre d'abonnements expirés", "Nombre d'utilisateurs inscrits",
                    "Nombre d'utilisateurs actifs", "Nombre total d'agences",
                    "Revenus journaliers du SaaS", "Revenus mensuels du SaaS",
                    "Revenus annuels du SaaS", "Revenus mensuels récurrents (MRR)",
                    "Revenus annuels récurrents (ARR)", "Taux de renouvellement",
                    "Taux de désabonnement", "Taux de conversion des périodes d'essai",
                    "Graphique d'évolution des inscriptions", "Répartition géographique des entreprises",
                    "Activités récentes de la plateforme", "Alertes administratives et techniques"
                )
            ),
            ModuleSeed(
                prefix = "SA", startIndex = 21, roleTier = SystemRoleTier.SUPER_ADMIN,
                moduleFr = "2.2 Gestion des entreprises", permissionCode = "saas.tenants.manage",
                scope = GovernanceScope.PLATFORM, screenRoute = "saas_admin",
                backendCollection = "organizations", securityRule = "Isolation stricte : aucune donnée client métier sans session d'assistance",
                titles = listOf(
                    "Liste de toutes les entreprises", "Recherche avancée",
                    "Filtrage par pays", "Filtrage par ville",
                    "Filtrage par secteur d'activité", "Filtrage par abonnement",
                    "Création administrative d'entreprise", "Consultation du profil administratif",
                    "Modification des informations administratives", "Validation des nouvelles inscriptions",
                    "Vérification des documents professionnels", "Activation d'entreprise",
                    "Suspension d'entreprise", "Réactivation d'entreprise",
                    "Archivage d'entreprise", "Procédure de suppression définitive contrôlée",
                    "Consultation des agences enregistrées", "Consultation des quotas utilisés",
                    "Transfert sécurisé de propriété", "Historique administratif de l'entreprise"
                )
            ),
            ModuleSeed(
                prefix = "SA", startIndex = 41, roleTier = SystemRoleTier.SUPER_ADMIN,
                moduleFr = "2.3 Gestion des utilisateurs", permissionCode = "saas.users.manage",
                scope = GovernanceScope.PLATFORM, screenRoute = "saas_admin",
                backendCollection = "users", securityRule = "Provisionnement serveur uniquement + révocation jetons",
                titles = listOf(
                    "Liste globale des comptes", "Recherche d'utilisateurs",
                    "Filtrage par rôle", "Filtrage par entreprise",
                    "Consultation du statut des comptes", "Activation de compte",
                    "Suspension de compte", "Réactivation de compte",
                    "Révocation des sessions", "Déclenchement d'une récupération de compte",
                    "Gestion des comptes non vérifiés", "Détection des comptes suspects",
                    "Consultation des événements de connexion", "Provisionnement sécurisé d'un Super-Admin",
                    "Gestion des demandes de suppression de compte"
                )
            ),
            ModuleSeed(
                prefix = "SA", startIndex = 56, roleTier = SystemRoleTier.SUPER_ADMIN,
                moduleFr = "2.4 Gestion des abonnements", permissionCode = "saas.subscriptions.manage",
                scope = GovernanceScope.PLATFORM, screenRoute = "saas_admin",
                backendCollection = "plans,subscriptions", securityRule = "Forfaits configurables + journalisation des changements",
                titles = listOf(
                    "Création de forfait", "Modification de forfait",
                    "Activation de forfait", "Désactivation de forfait",
                    "Configuration des prix mensuels", "Configuration des prix annuels",
                    "Configuration des périodes d'essai", "Configuration des quotas utilisateurs",
                    "Configuration des quotas agences", "Configuration des quotas de stockage",
                    "Configuration des modules inclus", "Gestion des modules supplémentaires",
                    "Gestion des promotions", "Création de codes promotionnels",
                    "Attribution d'un abonnement", "Prolongation exceptionnelle",
                    "Suspension d'abonnement", "Gestion des renouvellements",
                    "Historique des changements de forfait", "Configuration des délais de grâce"
                )
            ),
            ModuleSeed(
                prefix = "SA", startIndex = 76, roleTier = SystemRoleTier.SUPER_ADMIN,
                moduleFr = "2.5 Finances du SaaS", permissionCode = "saas.billing.view",
                scope = GovernanceScope.PLATFORM, screenRoute = "saas_admin",
                backendCollection = "platformPayments", securityRule = "Vérification serveur + webhooks signés GeniusPay",
                titles = listOf(
                    "Liste des paiements d'abonnement", "Suivi des paiements Wave",
                    "Suivi des paiements Orange Money", "Suivi des paiements MTN Money",
                    "Suivi des paiements Moov Money", "Vérification des transactions",
                    "Gestion des paiements échoués", "Gestion des paiements en attente",
                    "Rapprochement des transactions", "Gestion des remboursements SaaS",
                    "Factures d'abonnement", "Suivi des commissions de paiement",
                    "Exportation des transactions", "Rapports financiers SaaS",
                    "Configuration des passerelles de paiement"
                )
            ),
            ModuleSeed(
                prefix = "SA", startIndex = 91, roleTier = SystemRoleTier.SUPER_ADMIN,
                moduleFr = "2.6 Gestion des modules métiers", permissionCode = "saas.modules.manage",
                scope = GovernanceScope.PLATFORM, screenRoute = "saas_admin",
                backendCollection = "modules", securityRule = "Activation par entreprise + Feature Flags contrôlés",
                titles = listOf(
                    "Création d'un module métier", "Activation d'un module",
                    "Désactivation d'un module", "Gestion du module Pressing",
                    "Gestion du module Laverie", "Gestion du module Blanchisserie",
                    "Gestion des futurs secteurs commerciaux", "Configuration des fonctionnalités par module",
                    "Gestion des dépendances entre modules", "Attribution des modules aux forfaits",
                    "Activation par entreprise", "Gestion des versions",
                    "Déploiement progressif de fonctionnalités", "Gestion des Feature Flags",
                    "Historique des modifications"
                )
            ),
            ModuleSeed(
                prefix = "SA", startIndex = 106, roleTier = SystemRoleTier.SUPER_ADMIN,
                moduleFr = "2.7 Intelligence artificielle", permissionCode = "saas.ai.configure",
                scope = GovernanceScope.PLATFORM, screenRoute = "ai_assistant",
                backendCollection = "aiGovernance", securityRule = "Validation obligatoire avant mise en production + kill-switch",
                titles = listOf(
                    "Configuration des fournisseurs IA", "Gestion des modèles IA",
                    "Gestion des agents intelligents", "Génération assistée de modules métiers",
                    "Génération de modèles de formulaires", "Génération de rapports",
                    "Gestion des prompts système", "Suivi des consommations IA",
                    "Configuration des quotas IA", "Contrôle des coûts IA",
                    "Historique des requêtes autorisées", "Analyse des erreurs IA",
                    "Activation de l'IA par abonnement", "Validation des fonctionnalités générées",
                    "Désactivation d'urgence d'un agent IA"
                )
            ),
            ModuleSeed(
                prefix = "SA", startIndex = 121, roleTier = SystemRoleTier.SUPER_ADMIN,
                moduleFr = "2.8 Assistance et communication", permissionCode = "saas.support.manage",
                scope = GovernanceScope.PLATFORM, screenRoute = "help",
                backendCollection = "supportTickets", securityRule = "Sessions d'assistance temporaires, justifiées et auditées",
                titles = listOf(
                    "Gestion des tickets d'assistance", "Affectation des tickets",
                    "Réponse aux tickets", "Gestion des priorités",
                    "Historique des conversations", "Base de connaissances",
                    "Gestion des FAQ", "Publication d'annonces",
                    "Notifications globales", "Notifications ciblées par entreprise",
                    "Notifications par pays", "Campagnes e-mail",
                    "Campagnes SMS", "Notifications push Firebase",
                    "Sessions d'assistance temporaires et auditées"
                )
            ),
            ModuleSeed(
                prefix = "SA", startIndex = 136, roleTier = SystemRoleTier.SUPER_ADMIN,
                moduleFr = "2.9 Sécurité et supervision", permissionCode = "saas.security.audit",
                scope = GovernanceScope.PLATFORM, screenRoute = "roles_rbac",
                backendCollection = "auditLogs", securityRule = "Journaux d'audit immuables (aucune suppression autorisée)",
                titles = listOf(
                    "Journaux d'audit globaux", "Historique des connexions",
                    "Détection des tentatives d'intrusion", "Surveillance des accès suspects",
                    "Gestion des restrictions IP", "Gestion de l'authentification multifacteur",
                    "Surveillance Firebase", "Surveillance des API",
                    "Surveillance des Cloud Functions", "Surveillance des erreurs Crashlytics",
                    "Surveillance des performances", "Surveillance des coûts Firebase",
                    "Gestion des sauvegardes", "Restauration contrôlée des données",
                    "Gestion des incidents", "Activation du mode maintenance",
                    "Configuration des versions minimales Android", "Gestion des mises à jour obligatoires",
                    "Configuration de la rétention des données", "Gestion des incidents de confidentialité"
                )
            ),
            ModuleSeed(
                prefix = "SA", startIndex = 156, roleTier = SystemRoleTier.SUPER_ADMIN,
                moduleFr = "2.10 Paramètres généraux", permissionCode = "saas.settings.manage",
                scope = GovernanceScope.PLATFORM, screenRoute = "settings",
                backendCollection = "platformConfig", securityRule = "Administration plateforme auditée",
                titles = listOf(
                    "Identité visuelle du SaaS", "Gestion du logo",
                    "Gestion des pays", "Gestion des villes",
                    "Gestion des langues", "Gestion des devises",
                    "Configuration des fuseaux horaires", "Configuration des modèles de notifications",
                    "Configuration des modèles de factures SaaS", "Conditions générales d'utilisation",
                    "Politique de confidentialité", "Configuration des intégrations externes",
                    "Gestion des versions Android", "Configuration des paramètres d'inscription",
                    "Exportation des rapports administratifs"
                )
            )
        ).flatMap(::buildModule)
    }

    val adminPressingFeatures: List<GovernedFeatureEntry> by lazy {
        listOf(
            ModuleSeed(
                prefix = "AP", startIndex = 1, roleTier = SystemRoleTier.PRESSING_ADMIN,
                moduleFr = "3.1 Tableau de bord décisionnel", permissionCode = "dashboard.view",
                scope = GovernanceScope.ORGANIZATION, screenRoute = "dashboard",
                backendCollection = "organizations/{orgId}/analytics", securityRule = "Isolation stricte organizationId",
                titles = listOf(
                    "Commandes du jour", "Commandes en cours", "Commandes terminées",
                    "Commandes en retard", "Commandes non récupérées", "Nombre de clients",
                    "Nouveaux clients", "Nombre d'articles déposés", "Nombre d'articles traités",
                    "Chiffre d'affaires journalier", "Chiffre d'affaires mensuel", "Chiffre d'affaires annuel",
                    "Encaissements", "Dépenses", "Créances clients", "Bénéfices calculés",
                    "Graphiques financiers", "Performances des agences",
                    "Performances des employés", "Alertes et actions rapides"
                )
            ),
            ModuleSeed(
                prefix = "AP", startIndex = 21, roleTier = SystemRoleTier.PRESSING_ADMIN,
                moduleFr = "3.2 Gestion des commandes", permissionCode = "orders.manage",
                scope = GovernanceScope.ORGANIZATION, screenRoute = "orders",
                backendCollection = "organizations/{orgId}/orders", securityRule = "Calcul montant serveur + historique immuable",
                titles = listOf(
                    "Création d'une commande", "Sélection du client", "Création rapide d'un client",
                    "Génération du numéro de commande", "Ajout de plusieurs articles", "Sélection des prestations",
                    "Saisie des quantités", "Tarification à la pièce", "Tarification au kilogramme",
                    "Calcul automatique des montants", "Application de remises", "Application des frais express",
                    "Application des frais de livraison", "Photographies avant traitement", "Photographies après traitement",
                    "Enregistrement des défauts", "Enregistrement des taches", "Observations particulières",
                    "Date et heure de dépôt", "Date et heure de restitution", "Gestion des priorités",
                    "Modification contrôlée des commandes", "Duplication de commande", "Annulation contrôlée",
                    "Archivage", "Recherche et filtrage", "Génération de code QR",
                    "Impression des étiquettes", "Historique des modifications", "Exportation des commandes"
                )
            ),
            ModuleSeed(
                prefix = "AP", startIndex = 51, roleTier = SystemRoleTier.PRESSING_ADMIN,
                moduleFr = "3.3 Articles, services et tarifs", permissionCode = "pricing.update",
                scope = GovernanceScope.ORGANIZATION, screenRoute = "catalog",
                backendCollection = "organizations/{orgId}/pricing", securityRule = "Modification des tarifs réservée à l'Admin Pressing",
                titles = listOf(
                    "Création de catégories", "Création d'articles", "Modification d'articles",
                    "Ajout de photographies", "Activation d'articles", "Désactivation d'articles",
                    "Création de prestations", "Lavage simple", "Repassage simple",
                    "Lavage et repassage", "Nettoyage à sec", "Détachage",
                    "Blanchiment", "Services personnalisés", "Tarifs standards",
                    "Tarifs express", "Tarifs professionnels", "Tarifs par agence",
                    "Promotions", "Historique des tarifs"
                )
            ),
            ModuleSeed(
                prefix = "AP", startIndex = 71, roleTier = SystemRoleTier.PRESSING_ADMIN,
                moduleFr = "3.4 Atelier et production", permissionCode = "production.manage",
                scope = GovernanceScope.ORGANIZATION, screenRoute = "workshop_tracker",
                backendCollection = "organizations/{orgId}/productionTasks", securityRule = "Circuit 10 étapes tracé avec contrôle qualité",
                titles = listOf(
                    "Tableau Kanban de production", "Affectation des tâches", "Planification des traitements",
                    "Réception des vêtements", "Tri des vêtements", "Gestion du détachage",
                    "Gestion du lavage", "Gestion du nettoyage à sec", "Gestion du séchage",
                    "Gestion du repassage", "Gestion de l'emballage", "Contrôle qualité",
                    "Validation des articles", "Demande de retraitement", "Gestion des articles endommagés",
                    "Gestion des articles perdus", "Gestion des incidents", "Suivi des délais",
                    "Scan QR atelier", "Historique des traitements", "Gestion des machines",
                    "Planification de maintenance", "Suivi des pannes", "Mesure de la productivité",
                    "Validation de restitution"
                )
            ),
            ModuleSeed(
                prefix = "AP", startIndex = 96, roleTier = SystemRoleTier.PRESSING_ADMIN,
                moduleFr = "3.5 Gestion des clients", permissionCode = "customers.manage",
                scope = GovernanceScope.ORGANIZATION, screenRoute = "clients",
                backendCollection = "organizations/{orgId}/customers", securityRule = "Isolation client par entreprise + export contrôlé",
                titles = listOf(
                    "Liste des clients", "Création de client", "Modification de client",
                    "Profil client", "Photographie facultative", "Contacts multiples",
                    "Adresses multiples", "Historique des commandes", "Historique des paiements",
                    "Suivi des créances", "Catégorisation des clients", "Clients VIP",
                    "Programme de fidélité", "Points de fidélité", "Récompenses",
                    "Réclamations", "Satisfaction client", "Notifications personnalisées",
                    "Importation et exportation des clients", "Archivage et gestion des demandes de confidentialité"
                )
            ),
            ModuleSeed(
                prefix = "AP", startIndex = 116, roleTier = SystemRoleTier.PRESSING_ADMIN,
                moduleFr = "3.6 Caisse et paiements", permissionCode = "payments.manage",
                scope = GovernanceScope.ORGANIZATION, screenRoute = "pos_cash",
                backendCollection = "organizations/{orgId}/payments", securityRule = "Aucune suppression de transaction validée + approbation remboursements",
                titles = listOf(
                    "Ouverture de caisse", "Fermeture de caisse", "Fonds de caisse",
                    "Encaissement en espèces", "Encaissement Wave", "Encaissement Orange Money",
                    "Encaissement MTN Money", "Encaissement Moov Money", "Paiement bancaire",
                    "Paiement intégral", "Paiement partiel", "Paiement mixte",
                    "Paiement différé", "Calcul du reste à payer", "Gestion des avances",
                    "Décaissement", "Transfert de caisse", "Remboursement contrôlé",
                    "Validation des remboursements", "Vérification des transactions", "Rapprochement des paiements",
                    "Gestion des écarts de caisse", "Historique des transactions", "Rapport journalier de caisse",
                    "Exportation des opérations"
                )
            ),
            ModuleSeed(
                prefix = "AP", startIndex = 141, roleTier = SystemRoleTier.PRESSING_ADMIN,
                moduleFr = "3.7 Reçus et facturation", permissionCode = "invoices.manage",
                scope = GovernanceScope.ORGANIZATION, screenRoute = "invoices",
                backendCollection = "organizations/{orgId}/invoices", securityRule = "Numérotation séquentielle inaltérable + formats A4/A5/58mm/80mm",
                titles = listOf(
                    "Génération de reçu de dépôt", "Génération de reçu de paiement", "Génération de facture",
                    "Numérotation automatique", "Personnalisation du logo", "Personnalisation des coordonnées",
                    "Configuration des conditions de restitution", "Format A4", "Format A5",
                    "Format thermique 58 mm", "Format thermique 80 mm", "Impression Bluetooth compatible",
                    "Partage WhatsApp", "Exportation PDF et envoi par e-mail", "Gestion des avoirs et duplicatas"
                )
            ),
            ModuleSeed(
                prefix = "AP", startIndex = 156, roleTier = SystemRoleTier.PRESSING_ADMIN,
                moduleFr = "3.8 Comptabilité et finances (SYSCOHADA)", permissionCode = "accounting.view",
                scope = GovernanceScope.ORGANIZATION, screenRoute = "finance",
                backendCollection = "organizations/{orgId}/accountingEntries", securityRule = "Clôture comptable réservée à l'Admin Pressing",
                titles = listOf(
                    "Tableau de bord comptable", "Plan comptable", "Journal des ventes",
                    "Journal des achats", "Journal de caisse", "Journal de banque",
                    "Écritures comptables", "Recettes", "Dépenses",
                    "Catégories de dépenses", "Charges fixes", "Charges variables",
                    "Créances clients", "Dettes fournisseurs", "Gestion des immobilisations",
                    "Gestion des amortissements", "Grand livre", "Balance générale",
                    "Bilan", "Compte de résultat", "Tableau de trésorerie",
                    "Gestion des taxes", "Clôture comptable", "Analyse de rentabilité",
                    "Exportation des états financiers"
                )
            ),
            ModuleSeed(
                prefix = "AP", startIndex = 181, roleTier = SystemRoleTier.PRESSING_ADMIN,
                moduleFr = "3.9 Stocks et fournisseurs", permissionCode = "inventory.manage",
                scope = GovernanceScope.ORGANIZATION, screenRoute = "stocks",
                backendCollection = "organizations/{orgId}/inventory", securityRule = "Ajustements importants soumis à approbation",
                titles = listOf(
                    "Catalogue des produits", "Création de produit", "Catégories de produits",
                    "Gestion des détergents", "Gestion des détachants", "Gestion des emballages",
                    "Gestion des cintres", "Entrées de stock", "Sorties de stock",
                    "Transferts entre agences", "Inventaires", "Ajustements",
                    "Alertes de stock faible", "Suivi des consommations", "Valorisation des stocks",
                    "Gestion des fournisseurs", "Commandes fournisseurs", "Réception des achats",
                    "Historique des mouvements", "Rapports de stock"
                )
            ),
            ModuleSeed(
                prefix = "AP", startIndex = 201, roleTier = SystemRoleTier.PRESSING_ADMIN,
                moduleFr = "3.10 Gestion du personnel", permissionCode = "staff.manage",
                scope = GovernanceScope.ORGANIZATION, screenRoute = "staff",
                backendCollection = "organizations/{orgId}/employees", securityRule = "Salaires strictement interdits aux gestionnaires",
                titles = listOf(
                    "Création d'employé", "Profil employé", "Modification des informations",
                    "Affectation à une agence", "Gestion des postes", "Gestion des contrats",
                    "Planning de travail", "Pointage", "Présences",
                    "Absences", "Retards", "Congés",
                    "Heures supplémentaires", "Salaires", "Primes",
                    "Commissions", "Avances sur salaire", "Évaluation des performances",
                    "Historique des activités", "Désactivation d'employé"
                )
            ),
            ModuleSeed(
                prefix = "AP", startIndex = 221, roleTier = SystemRoleTier.PRESSING_ADMIN,
                moduleFr = "3.11 Gestionnaires et permissions", permissionCode = "permissions.manage",
                scope = GovernanceScope.ORGANIZATION, screenRoute = "roles_rbac",
                backendCollection = "organizations/{orgId}/memberships", securityRule = "Anti-élévation + Explicit Deny Overrides + Audit obligatoire",
                titles = listOf(
                    "Création de gestionnaire", "Invitation de gestionnaire", "Activation de compte",
                    "Suspension de compte", "Réactivation de compte", "Attribution des agences",
                    "Attribution des modules", "Autorisation de consultation", "Autorisation de création",
                    "Autorisation de modification", "Autorisation d'archivage", "Autorisation d'impression",
                    "Autorisation d'exportation", "Autorisation d'encaissement", "Autorisation de décaissement",
                    "Autorisation de remise", "Limite de remise", "Limite de remboursement",
                    "Limite de dépenses", "Restrictions horaires", "Permissions temporaires",
                    "Profils de permissions", "Gestion des demandes d'approbation", "Révocation des sessions",
                    "Historique des modifications des droits"
                )
            ),
            ModuleSeed(
                prefix = "AP", startIndex = 246, roleTier = SystemRoleTier.PRESSING_ADMIN,
                moduleFr = "3.12 Gestion multi-agences", permissionCode = "branches.manage",
                scope = GovernanceScope.ORGANIZATION, screenRoute = "settings",
                backendCollection = "organizations/{orgId}/branches", securityRule = "Quotas agences vérifiés par forfait",
                titles = listOf(
                    "Création d'agence", "Modification d'agence", "Géolocalisation",
                    "Gestion des contacts", "Gestion des horaires", "Gestion des responsables",
                    "Affectation des employés", "Gestion des stocks par agence", "Gestion des caisses par agence",
                    "Gestion des tarifs par agence", "Transfert de commandes", "Transfert de produits",
                    "Comparaison des performances", "Rapports consolidés", "Désactivation d'agence"
                )
            ),
            ModuleSeed(
                prefix = "AP", startIndex = 261, roleTier = SystemRoleTier.PRESSING_ADMIN,
                moduleFr = "3.13 Collectes et livraisons", permissionCode = "deliveries.manage",
                scope = GovernanceScope.ORGANIZATION, screenRoute = "deliveries",
                backendCollection = "organizations/{orgId}/deliveries", securityRule = "Preuve photo/signature + code de confirmation",
                titles = listOf(
                    "Planification des collectes", "Planification des livraisons", "Gestion des adresses",
                    "Gestion des zones", "Configuration des frais", "Affectation des livreurs",
                    "Géolocalisation autorisée", "Suivi des livraisons", "Notifications clients",
                    "Preuve photographique", "Signature électronique", "Code de confirmation",
                    "Gestion des incidents", "Historique des livraisons", "Rapports de livraison"
                )
            ),
            ModuleSeed(
                prefix = "AP", startIndex = 276, roleTier = SystemRoleTier.PRESSING_ADMIN,
                moduleFr = "3.14 Marketing et fidélisation", permissionCode = "marketing.manage",
                scope = GovernanceScope.ORGANIZATION, screenRoute = "marketing",
                backendCollection = "organizations/{orgId}/campaigns", securityRule = "Consentement client + aucune fuite cross-tenant",
                titles = listOf(
                    "Campagnes promotionnelles", "Coupons de réduction", "Codes promotionnels",
                    "Programme de parrainage", "Cartes de fidélité", "Offres personnalisées",
                    "Campagnes SMS", "Campagnes WhatsApp via intégration autorisée", "Campagnes e-mail",
                    "Notifications push", "Rappels de retrait", "Relance des clients inactifs",
                    "Relance des impayés", "Enquêtes de satisfaction", "Analyse des campagnes"
                )
            ),
            ModuleSeed(
                prefix = "AP", startIndex = 291, roleTier = SystemRoleTier.PRESSING_ADMIN,
                moduleFr = "3.15 Intelligence artificielle", permissionCode = "ai.assistant.use",
                scope = GovernanceScope.ORGANIZATION, screenRoute = "ai_assistant",
                backendCollection = "organizations/{orgId}/aiSessions", securityRule = "Module IA activé par abonnement Business/Enterprise",
                titles = listOf(
                    "Assistant IA de gestion", "Analyse du chiffre d'affaires", "Prévisions des ventes",
                    "Prévisions de fréquentation", "Prévisions des stocks", "Suggestions tarifaires",
                    "Détection d'anomalies financières", "Analyse des dépenses", "Analyse des performances",
                    "Génération de rapports", "Génération de messages clients", "Suggestions marketing",
                    "Assistance à la planification", "Suggestions de fonctionnalités personnalisées",
                    "Recommandations de rentabilité"
                )
            ),
            ModuleSeed(
                prefix = "AP", startIndex = 306, roleTier = SystemRoleTier.PRESSING_ADMIN,
                moduleFr = "3.16 Rapports et statistiques", permissionCode = "reports.view",
                scope = GovernanceScope.ORGANIZATION, screenRoute = "reports",
                backendCollection = "organizations/{orgId}/reports", securityRule = "Exportations journalisées + filtrées par périmètre",
                titles = listOf(
                    "Rapport des commandes", "Rapport des ventes", "Rapport des paiements",
                    "Rapport des dépenses", "Rapport des bénéfices", "Rapport des créances",
                    "Rapport des clients", "Rapport des prestations", "Rapport des employés",
                    "Rapport des agences", "Rapport des stocks", "Rapport des livraisons",
                    "Comparaison des périodes", "Exportation Excel", "Exportation PDF"
                )
            ),
            ModuleSeed(
                prefix = "AP", startIndex = 321, roleTier = SystemRoleTier.PRESSING_ADMIN,
                moduleFr = "3.17 Abonnement et paramètres", permissionCode = "settings.manage",
                scope = GovernanceScope.ORGANIZATION, screenRoute = "settings",
                backendCollection = "organizations/{orgId}/settings", securityRule = "Audit entreprise en lecture seule + MFA",
                titles = listOf(
                    "Consultation de l'abonnement", "Renouvellement", "Changement de forfait",
                    "Achat de modules", "Historique des paiements SaaS", "Factures d'abonnement",
                    "Consultation des quotas", "Paramètres de l'entreprise", "Gestion du logo",
                    "Configuration des horaires", "Configuration des contacts", "Configuration des notifications",
                    "Configuration des reçus", "Configuration des moyens de paiement", "Paramètres de sécurité",
                    "Authentification multifacteur", "Journaux d'audit de l'entreprise",
                    "Exportation des données autorisées", "Gestion du portail client", "Assistance technique"
                )
            )
        ).flatMap(::buildModule)
    }

    val managerPressingFeatures: List<GovernedFeatureEntry> by lazy {
        listOf(
            ModuleSeed(
                prefix = "GP", startIndex = 1, roleTier = SystemRoleTier.PRESSING_MANAGER,
                moduleFr = "4.1 Tableau de bord opérationnel", permissionCode = "dashboard.view",
                scope = GovernanceScope.BRANCH, screenRoute = "dashboard",
                backendCollection = "organizations/{orgId}/orders", securityRule = "Tableau de bord filtré dynamiquement par droits accordés",
                titles = listOf(
                    "Commandes autorisées du jour", "Commandes assignées", "Commandes en cours",
                    "Commandes prêtes", "Commandes en retard", "Tâches assignées",
                    "Notifications personnelles", "Activités personnelles",
                    "Indicateurs de performance personnelle", "Actions rapides autorisées"
                )
            ),
            ModuleSeed(
                prefix = "GP", startIndex = 11, roleTier = SystemRoleTier.PRESSING_MANAGER,
                moduleFr = "4.2 Gestion des commandes", permissionCode = "orders.create",
                scope = GovernanceScope.BRANCH, screenRoute = "orders",
                backendCollection = "organizations/{orgId}/orders", securityRule = "Annulation définitive soumise à demande d'approbation",
                titles = listOf(
                    "Création de commande", "Recherche de commande", "Consultation des commandes autorisées",
                    "Sélection du client", "Création rapide de client", "Ajout d'articles",
                    "Sélection des prestations", "Saisie des quantités", "Consultation des tarifs",
                    "Calcul automatique du montant", "Saisie des observations", "Photographies des vêtements",
                    "Enregistrement des défauts", "Sélection des délais", "Modification de brouillon",
                    "Modification de commande si autorisée", "Demande d'annulation", "Impression du reçu",
                    "Scan du code QR", "Consultation de l'historique autorisé"
                )
            ),
            ModuleSeed(
                prefix = "GP", startIndex = 31, roleTier = SystemRoleTier.PRESSING_MANAGER,
                moduleFr = "4.3 Gestion des clients", permissionCode = "customers.view",
                scope = GovernanceScope.BRANCH, screenRoute = "clients",
                backendCollection = "organizations/{orgId}/customers", securityRule = "Exportation massive interdite par défaut",
                titles = listOf(
                    "Recherche de client", "Création de client", "Consultation du profil autorisé",
                    "Modification des coordonnées si autorisée", "Consultation des commandes du client",
                    "Consultation du solde nécessaire à l'encaissement", "Enregistrement d'une réclamation",
                    "Enregistrement d'une observation", "Notification de commande prête",
                    "Enregistrement d'une restitution"
                )
            ),
            ModuleSeed(
                prefix = "GP", startIndex = 41, roleTier = SystemRoleTier.PRESSING_MANAGER,
                moduleFr = "4.4 Atelier et production", permissionCode = "production.update",
                scope = GovernanceScope.ASSIGNED, screenRoute = "workshop_tracker",
                backendCollection = "organizations/{orgId}/productionTasks", securityRule = "Contrôle qualité uniquement si explicitement autorisé",
                titles = listOf(
                    "Consultation des tâches assignées", "Réception des articles", "Tri",
                    "Détachage", "Lavage", "Nettoyage à sec",
                    "Séchage", "Repassage", "Emballage",
                    "Mise à jour du statut autorisé", "Photographie après traitement", "Contrôle qualité si autorisé",
                    "Signalement d'incident", "Signalement d'article endommagé", "Demande de retraitement"
                )
            ),
            ModuleSeed(
                prefix = "GP", startIndex = 56, roleTier = SystemRoleTier.PRESSING_MANAGER,
                moduleFr = "4.5 Caisse et encaissement", permissionCode = "payments.collect",
                scope = GovernanceScope.OWN, screenRoute = "pos_cash",
                backendCollection = "organizations/{orgId}/cashSessions", securityRule = "Plafonds remise/dépense + remboursement soumis à approbation",
                titles = listOf(
                    "Ouverture de sa caisse", "Encaissement en espèces", "Encaissement Wave",
                    "Encaissement Orange Money", "Encaissement MTN Money", "Encaissement Moov Money",
                    "Enregistrement d'un paiement partiel", "Enregistrement d'un paiement mixte",
                    "Impression du reçu de paiement", "Consultation de ses transactions",
                    "Application d'une remise autorisée", "Demande de remboursement",
                    "Décaissement autorisé", "Fermeture de sa caisse", "Rapport de sa session de caisse"
                )
            ),
            ModuleSeed(
                prefix = "GP", startIndex = 71, roleTier = SystemRoleTier.PRESSING_MANAGER,
                moduleFr = "4.6 Gestion des stocks", permissionCode = "inventory.view",
                scope = GovernanceScope.BRANCH, screenRoute = "stocks",
                backendCollection = "organizations/{orgId}/inventory", securityRule = "Permissions stock optionnelles par agence assignée",
                titles = listOf(
                    "Consultation des stocks autorisés", "Recherche de produit", "Enregistrement d'une consommation",
                    "Sortie de stock autorisée", "Entrée de stock autorisée", "Participation à l'inventaire",
                    "Signalement de rupture", "Demande de réapprovisionnement",
                    "Demande de transfert", "Consultation de ses mouvements"
                )
            ),
            ModuleSeed(
                prefix = "GP", startIndex = 81, roleTier = SystemRoleTier.PRESSING_MANAGER,
                moduleFr = "4.7 Collectes et livraisons", permissionCode = "deliveries.update",
                scope = GovernanceScope.ASSIGNED, screenRoute = "deliveries",
                backendCollection = "organizations/{orgId}/deliveries", securityRule = "Uniquement livraisons assignées + preuve obligatoire",
                titles = listOf(
                    "Consultation des livraisons assignées", "Consultation des adresses nécessaires",
                    "Contact du client", "Démarrage de collecte", "Confirmation de collecte",
                    "Mise à jour de livraison", "Enregistrement d'une preuve",
                    "Enregistrement de signature", "Confirmation de livraison", "Signalement d'incident"
                )
            ),
            ModuleSeed(
                prefix = "GP", startIndex = 91, roleTier = SystemRoleTier.PRESSING_MANAGER,
                moduleFr = "4.8 Profil, notifications et autorisations", permissionCode = "profile.own.view",
                scope = GovernanceScope.OWN, screenRoute = "profile",
                backendCollection = "users/{userId}", securityRule = "Lecture seule sur ses permissions (aucune auto-élévation)",
                titles = listOf(
                    "Consultation de son profil", "Modification de sa photo", "Modification de son mot de passe",
                    "Consultation de ses permissions", "Consultation de ses agences autorisées",
                    "Demande d'autorisation exceptionnelle", "Suivi des demandes d'approbation",
                    "Consultation des notifications", "Consultation de ses activités", "Déconnexion sécurisée"
                )
            )
        ).flatMap(::buildModule)
    }

    val allFeatures: List<GovernedFeatureEntry> by lazy {
        superAdminFeatures + adminPressingFeatures + managerPressingFeatures
    }

    val byId: Map<String, GovernedFeatureEntry> by lazy {
        allFeatures.associateBy { it.id }
    }

    fun featuresForRole(roleTier: SystemRoleTier): List<GovernedFeatureEntry> = when (roleTier) {
        SystemRoleTier.SUPER_ADMIN -> superAdminFeatures
        SystemRoleTier.PRESSING_ADMIN -> adminPressingFeatures
        SystemRoleTier.PRESSING_MANAGER -> managerPressingFeatures
        SystemRoleTier.CLIENT_PORTAL -> emptyList()
    }

    /**
     * 20 mandatory RBAC/ABAC security checks from Section 12 of the specification,
     * mapped directly to automated verification tests in this repository.
     */
    val securityValidationChecklist: List<SecurityChecklistEntry> = listOf(
        SecurityChecklistEntry("SEC-01", "Un gestionnaire ne peut pas accéder au tableau de bord Super-Admin.", "RbacAbacSecurityTest"),
        SecurityChecklistEntry("SEC-02", "Un Admin Pressing ne peut pas consulter une autre entreprise.", "RbacAbacSecurityTest + firestore.test.js"),
        SecurityChecklistEntry("SEC-03", "Un gestionnaire ne peut pas modifier ses propres permissions.", "RbacAbacSecurityTest + firestore.test.js"),
        SecurityChecklistEntry("SEC-04", "Un gestionnaire ne peut pas créer un Super-Admin.", "RbacAbacSecurityTest + firestore.test.js"),
        SecurityChecklistEntry("SEC-05", "Un gestionnaire ne peut pas consulter une agence non autorisée.", "RbacAbacSecurityTest"),
        SecurityChecklistEntry("SEC-06", "Un réceptionniste sans droit de caisse ne peut pas encaisser.", "RbacAbacSecurityTest"),
        SecurityChecklistEntry("SEC-07", "Un gestionnaire sans droit de remise ne peut pas modifier le prix.", "RbacAbacSecurityTest"),
        SecurityChecklistEntry("SEC-08", "Une remise supérieure au plafond exige une approbation.", "RbacAbacSecurityTest"),
        SecurityChecklistEntry("SEC-09", "Un remboursement non approuvé est bloqué.", "RbacAbacSecurityTest"),
        SecurityChecklistEntry("SEC-10", "Un compte suspendu ne peut plus effectuer d'opérations métier.", "RbacAbacSecurityTest"),
        SecurityChecklistEntry("SEC-11", "Une permission révoquée est effectivement bloquée côté serveur.", "RbacAbacSecurityTest + firestore.test.js"),
        SecurityChecklistEntry("SEC-12", "Un module non souscrit est inaccessible.", "RbacAbacSecurityTest"),
        SecurityChecklistEntry("SEC-13", "Une requête API directe ne contourne pas les permissions.", "firestore.test.js"),
        SecurityChecklistEntry("SEC-14", "Un accès direct à Firestore ne contourne pas l'isolation.", "firestore.test.js"),
        SecurityChecklistEntry("SEC-15", "Un fichier d'une autre entreprise est inaccessible.", "firestore.test.js"),
        SecurityChecklistEntry("SEC-16", "Une demande approuvée ne peut pas être exécutée deux fois.", "RbacAbacSecurityTest"),
        SecurityChecklistEntry("SEC-17", "Un utilisateur ne peut pas effacer les journaux d'audit.", "firestore.test.js"),
        SecurityChecklistEntry("SEC-18", "Un gestionnaire ne peut pas consulter les salaires.", "RbacAbacSecurityTest"),
        SecurityChecklistEntry("SEC-19", "Une opération financière hors connexion ne peut pas être confirmée définitivement.", "RbacAbacSecurityTest"),
        SecurityChecklistEntry("SEC-20", "Une notification ne divulgue pas de données confidentielles non autorisées.", "AuthModuleSecurityTest")
    )
}
