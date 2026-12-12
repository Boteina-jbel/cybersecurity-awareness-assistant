package com.project.cyberassistant.knowledge.service;

import com.project.cyberassistant.document.entity.DocumentCategory;
import com.project.cyberassistant.document.entity.IngestionStatus;
import com.project.cyberassistant.document.repository.KnowledgeDocumentRepository;
import com.project.cyberassistant.knowledge.dto.CategoryOverviewDto;
import com.project.cyberassistant.knowledge.dto.DailyTipDto;
import com.project.cyberassistant.knowledge.dto.SuggestedPromptDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class KnowledgeExplorerService {

    private final KnowledgeDocumentRepository documentRepository;

    public KnowledgeExplorerService(KnowledgeDocumentRepository documentRepository) {
        this.documentRepository = documentRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryOverviewDto> getCategories(String lang) {
        boolean fr = "fr".equalsIgnoreCase(lang);
        return List.of(
                buildCategory(DocumentCategory.PHISHING_SOCIAL_ENGINEERING,
                        fr ? "Hameçonnage & Ingénierie Sociale" : "Phishing & Social Engineering",
                        fr ? "Reconnaître les faux e-mails, SMS (smishing), arnaques au faux support technique et tentatives de manipulation."
                           : "Spot deceptive emails, smishing, vishing, fake tech support scams, and social engineering tactics.",
                        "mail-alert", "#00D4FF",
                        fr ? List.of("Comment reconnaître un e-mail de phishing ?", "Que faire si j'ai cliqué sur un lien d'hameçonnage ?")
                           : List.of("How can I spot a phishing email or smishing text?", "What should I do if I clicked a suspicious phishing link?")),

                buildCategory(DocumentCategory.PASSWORDS_AUTHENTICATION,
                        fr ? "Mots de Passe & Authentification (MFA)" : "Passwords & Authentication (MFA)",
                        fr ? "Passphrases robustes, gestionnaires de mots de passe, passkeys FIDO2 et authentification multifacteur selon NIST SP 800-63B-4."
                           : "Strong passphrases, password managers, FIDO2 passkeys, hashing, and phishing-resistant MFA per NIST SP 800-63B-4.",
                        "shield-key", "#00E5A8",
                        fr ? List.of("Pourquoi la double authentification (MFA) est-elle essentielle ?", "Comment bien gérer ses mots de passe ?")
                           : List.of("Why is phishing-resistant MFA stronger than SMS codes?", "What does NIST SP 800-63B-4 recommend for passwords?")),

                buildCategory(DocumentCategory.MALWARE_RANSOMWARE,
                        fr ? "Malwares & Rançongiciels" : "Malware & Ransomware",
                        fr ? "Prévention, sauvegardes hors ligne, isolement réseau et conduite à tenir face aux rançongiciels et malwares."
                           : "Defense against ransomware, Trojans, and spyware; offline backups, containment, and CISA #StopRansomware steps.",
                        "bug-shield", "#FF6B6B",
                        fr ? List.of("Que faire immédiatement en cas d'attaque par rançongiciel ?", "Pourquoi ne faut-il jamais payer une rançon ?")
                           : List.of("What are the first steps to contain a ransomware infection?", "How do offline backups protect against ransomware?")),

                buildCategory(DocumentCategory.WEB_APPLICATION_SECURITY,
                        fr ? "Sécurité des Applications Web" : "Web Application Security",
                        fr ? "Défenses OWASP contre l'injection SQL, le XSS, le CSRF, la validation des entrées et les contrôles ASVS."
                           : "OWASP defensive patterns against SQL Injection, Cross-Site Scripting (XSS), CSRF, and insecure inputs.",
                        "code-lock", "#A855F7",
                        fr ? List.of("Comment prévenir l'injection SQL dans une application web ?", "Comment se protéger contre les failles XSS ?")
                           : List.of("How do prepared statements prevent SQL Injection?", "What are the OWASP defenses against Cross-Site Scripting (XSS)?")),

                buildCategory(DocumentCategory.NETWORK_DATA_SECURITY,
                        fr ? "Sécurité Réseau, Wi-Fi & Données" : "Network, Wi-Fi & Data Privacy",
                        fr ? "Sécuriser son routeur domestique (WPA3), les risques du Wi-Fi public et la protection des données personnelles (PII)."
                           : "Securing home routers (WPA3), public Wi-Fi risks, PII confidentiality, and social media privacy.",
                        "wifi-lock", "#38BDF8",
                        fr ? List.of("Quels sont les risques des réseaux Wi-Fi publics ?", "Comment protéger ma vie privée sur les réseaux sociaux ?")
                           : List.of("How do I secure my home Wi-Fi router?", "How should organizations protect Personally Identifiable Information (PII)?")),

                buildCategory(DocumentCategory.CYBERSECURITY_AWARENESS_BEST_PRACTICES,
                        fr ? "Sensibilisation & Réponse aux Incidents" : "Awareness, Frameworks & Incident Response",
                        fr ? "NIST CSF 2.0, gestion d'incidents SP 800-61r3, panorama ENISA, divulgation coordonnée CERT/CC et hygiène numérique."
                           : "NIST CSF 2.0, SP 800-61r3 incident response, ENISA threat landscape, CERT/CC CVD, and daily cyber hygiene.",
                        "radar", "#F59E0B",
                        fr ? List.of("Quelles sont les 6 fonctions du NIST CSF 2.0 ?", "Quelles sont les 4 bonnes pratiques quotidiennes de cybersécurité ?")
                           : List.of("What are the six core functions of NIST CSF 2.0?", "How does NIST SP 800-61r3 structure incident response?"))
        );
    }

    public DailyTipDto getDailyTip(String lang) {
        boolean fr = "fr".equalsIgnoreCase(lang);
        List<DailyTipDto> tips = fr ? List.of(
                new DailyTipDto(
                        "Activez la double authentification (MFA)",
                        "Même si votre mot de passe est volé lors d'un hameçonnage, l'authentification multifacteur (application TOTP ou clé FIDO2/Passkey) bloque la grande majorité des prises de contrôle de comptes.",
                        "PASSWORDS_AUTHENTICATION",
                        "Cybermalveillance.gouv.fr & CISA",
                        "https://www.cybermalveillance.gouv.fr/tous-nos-contenus/bonnes-pratiques/mots-de-passe"
                ),
                new DailyTipDto(
                        "Sauvegardes 3-2-1 déconnectées contre les rançongiciels",
                        "Conservez au moins une copie de vos données essentielles sur un support hors ligne (déconnecté du réseau) afin de pouvoir restaurer sans jamais payer de rançon.",
                        "MALWARE_RANSOMWARE",
                        "Cybermalveillance.gouv.fr & CISA #StopRansomware",
                        "https://www.cybermalveillance.gouv.fr/tous-nos-contenus/fiches-reflexes/rancongiciels-ransomwares"
                ),
                new DailyTipDto(
                        "Vérifiez toujours l'expéditeur hors-bande",
                        "Face à un message urgent de votre banque ou administration, ne cliquez jamais sur le lien : ouvrez vous-même le site officiel dans votre navigateur ou appelez un numéro vérifié.",
                        "PHISHING_SOCIAL_ENGINEERING",
                        "Cybermalveillance.gouv.fr",
                        "https://www.cybermalveillance.gouv.fr/tous-nos-contenus/fiches-reflexes/hameconnage-phishing"
                )
        ) : List.of(
                new DailyTipDto(
                        "Upgrade to Phishing-Resistant MFA (Passkeys / FIDO2)",
                        "NIST SP 800-63B-4 and CISA strongly recommend FIDO2/WebAuthn passkeys or hardware security keys, which cryptographically verify the real domain and block adversary-in-the-middle phishing.",
                        "PASSWORDS_AUTHENTICATION",
                        "NIST SP 800-63B-4 & CISA",
                        "https://csrc.nist.gov/pubs/sp/800/63b/4/final"
                ),
                new DailyTipDto(
                        "Maintain Offline, Immutable Backups",
                        "Modern ransomware actively seeks and encrypts network-attached backups. Keep offline, tested backups disconnected from your primary network so you can recover safely.",
                        "MALWARE_RANSOMWARE",
                        "CISA #StopRansomware Guide (2025)",
                        "https://www.cisa.gov/resources-tools/resources/stopransomware-guide"
                ),
                new DailyTipDto(
                        "Use Unique Passphrases & a Password Manager",
                        "Reusing passwords turns a single third-party data breach into an account takeover everywhere else. Use a reputable password manager to generate unique 16+ character credentials.",
                        "PASSWORDS_AUTHENTICATION",
                        "CISA Secure Our World",
                        "https://www.cisa.gov/secure-our-world"
                ),
                new DailyTipDto(
                        "Never Build SQL Queries with String Concatenation",
                        "Per OWASP SQL Injection Prevention, always use parameterized queries (prepared statements) so untrusted user input is strictly treated as data, never executable SQL syntax.",
                        "WEB_APPLICATION_SECURITY",
                        "OWASP Cheat Sheet Series",
                        "https://cheatsheetseries.owasp.org/cheatsheets/SQL_Injection_Prevention_Cheat_Sheet.html"
                )
        );
        int idx = Math.floorMod(LocalDate.now().getDayOfYear(), tips.size());
        return tips.get(idx);
    }

    public List<SuggestedPromptDto> getSuggestedPrompts(String lang, DocumentCategory category) {
        boolean fr = "fr".equalsIgnoreCase(lang);
        List<SuggestedPromptDto> all = fr ? List.of(
                new SuggestedPromptDto("Quels sont les signes d'un e-mail de phishing et comment réagir ?", DocumentCategory.PHISHING_SOCIAL_ENGINEERING),
                new SuggestedPromptDto("Comment choisir un mot de passe robuste et configurer la MFA ?", DocumentCategory.PASSWORDS_AUTHENTICATION),
                new SuggestedPromptDto("Que faire immédiatement en cas d'attaque par rançongiciel ?", DocumentCategory.MALWARE_RANSOMWARE),
                new SuggestedPromptDto("Comment prévenir les vulnérabilités SQL Injection et XSS ?", DocumentCategory.WEB_APPLICATION_SECURITY),
                new SuggestedPromptDto("Comment sécuriser mon réseau Wi-Fi domestique et mes données ?", DocumentCategory.NETWORK_DATA_SECURITY),
                new SuggestedPromptDto("Expliquez les 6 fonctions du NIST Cybersecurity Framework 2.0", DocumentCategory.CYBERSECURITY_AWARENESS_BEST_PRACTICES)
        ) : List.of(
                new SuggestedPromptDto("How can I recognize and report a phishing attack?", DocumentCategory.PHISHING_SOCIAL_ENGINEERING),
                new SuggestedPromptDto("What does NIST SP 800-63B-4 recommend for passwords and MFA?", DocumentCategory.PASSWORDS_AUTHENTICATION),
                new SuggestedPromptDto("What are the immediate containment steps for ransomware?", DocumentCategory.MALWARE_RANSOMWARE),
                new SuggestedPromptDto("How do parameterized queries prevent SQL Injection?", DocumentCategory.WEB_APPLICATION_SECURITY),
                new SuggestedPromptDto("How do I secure my home Wi-Fi router and protect PII?", DocumentCategory.NETWORK_DATA_SECURITY),
                new SuggestedPromptDto("Explain the six core functions of NIST CSF 2.0", DocumentCategory.CYBERSECURITY_AWARENESS_BEST_PRACTICES)
        );
        if (category == null) {
            return all;
        }
        return all.stream().filter(p -> p.category() == category).toList();
    }

    private CategoryOverviewDto buildCategory(
            DocumentCategory category,
            String title,
            String description,
            String icon,
            String accentColor,
            List<String> starterPrompts
    ) {
        long count = documentRepository.countByCategoryAndStatus(category, IngestionStatus.INDEXED);
        return new CategoryOverviewDto(
                category,
                category.getSlug(),
                title,
                description,
                icon,
                accentColor,
                count,
                starterPrompts
        );
    }
}
