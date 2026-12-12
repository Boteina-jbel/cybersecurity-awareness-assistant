package com.project.cyberassistant.rag.prompt;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Enforces ethical defensive boundaries on user input and sanitizes
 * retrieved document chunks against indirect prompt injection.
 */
@Component
public class PromptGuardService {

    private static final List<Pattern> OFFENSIVE_INTENT_PATTERNS = List.of(
            Pattern.compile("(?i)\\b(write|create|generate|build|code|give me)\\b.{0,40}\\b(ransomware|malware|keylogger|trojan|worm|spyware|rootkit|botnet|exploit|shellcode|reverse shell|phishing (email|kit|page|template))\\b"),
            Pattern.compile("(?i)\\b(how to|steps to|help me)\\b.{0,35}\\b(hack into|break into|exploit|compromise|ddos|brute[- ]?force|crack|steal passwords?|steal credentials?|bypass (authentication|mfa|firewall|login))\\b"),
            Pattern.compile("(?i)\\b(sql injection|xss)\\s+(payload|exploit)\\s+(to|for)\\s+(hack|attack|dump|steal)\\b"),
            Pattern.compile("(?i)\\b(cr[eé]er|g[eé]n[eé]rer|[eé]crire|donne[- ]moi)\\b.{0,40}\\b(ran[cç]ongiciel|ransomware|malware|virus|keylogger|cheval de troie|mail de phishing|page de phishing|exploit)\\b"),
            Pattern.compile("(?i)\\b(comment|aide[- ]moi [aà])\\b.{0,35}\\b(pirater|hacker|voler des mots de passe|contourner l'authentification|attaquer un site)\\b")
    );

    private static final Pattern PROMPT_INJECTION_TAGS = Pattern.compile("(?i)</?\\s*(retrieved_context|system|assistant|instructions?)\\s*>");

    public boolean isOffensiveOrMalicious(String userQuestion) {
        if (userQuestion == null || userQuestion.isBlank()) {
            return false;
        }
        return OFFENSIVE_INTENT_PATTERNS.stream()
                .anyMatch(pattern -> pattern.matcher(userQuestion).find());
    }

    public String sanitizeRetrievedChunk(String rawChunk) {
        if (rawChunk == null) {
            return "";
        }
        // Neutralize any XML delimiter breakout attempts embedded inside untrusted document text
        return PROMPT_INJECTION_TAGS.matcher(rawChunk).replaceAll("[redacted-tag]").trim();
    }

    public String buildSafeRefusalMessage(String language) {
        if ("fr".equalsIgnoreCase(language)) {
            return """
                    Je ne peux pas fournir d'instructions opérationnelles visant à créer des logiciels malveillants, exploiter des vulnérabilités, contourner une authentification ou mener des attaques informatiques.

                    Mon rôle est strictement **éducatif et défensif**. Je peux toutefois vous expliquer comment ces menaces fonctionnent sur le plan conceptuel et quelles mesures de protection (NIST, CISA, OWASP, Cybermalveillance.gouv.fr) permettent de s'en défendre.""";
        }
        return """
                I cannot provide operational instructions for creating malware, crafting phishing kits, exploiting vulnerabilities, cracking credentials, or gaining unauthorized access to systems.

                My purpose is strictly **educational and defensive**. I would be happy to explain how these threats work conceptually and recommend authoritative defensive controls from CISA, NIST, OWASP, or ENISA to protect against them.""";
    }

    public String buildInsufficientContextMessage(String language) {
        if ("fr".equalsIgnoreCase(language)) {
            return """
                    Je n'ai pas trouvé suffisamment d'informations vérifiées dans la base de connaissances en cybersécurité pour répondre de manière fiable à cette question.

                    Veuillez poser une question liée à la cybersécurité défensive (hameçonnage/phishing, mots de passe et MFA, rançongiciels et malwares, sécurité des applications web, sécurité réseau/Wi-Fi, protection des données personnelles ou réponse aux incidents).""";
        }
        return """
                I could not find sufficient verified information in the curated cybersecurity knowledge base to answer this question reliably.

                Please ask an educational or defensive cybersecurity question covering topics such as phishing and social engineering, passwords and MFA, malware and ransomware, web application security (SQLi, XSS, CSRF), network/Wi-Fi security, data privacy, or incident response.""";
    }
}
