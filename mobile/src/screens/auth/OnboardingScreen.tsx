import React, { useState } from 'react';
import { View, Text, StyleSheet, TouchableOpacity } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { MaterialCommunityIcons } from '@expo/vector-icons';
import { Colors, Radii, Spacing } from '../../theme/colors';
import { CyberButton } from '../../components/CyberButton';
import { useAuth } from '../../contexts/AuthContext';

const SLIDES = [
  {
    icon: 'shield-search' as const,
    color: Colors.primary,
    tag: 'VERIFIED KNOWLEDGE BASE',
    title: 'Grounded in Official Security Standards',
    description:
      'Every answer retrieves directly from curated CISA, NIST, OWASP, ENISA, CERT/CC, and Cybermalveillance.gouv.fr publications.',
  },
  {
    icon: 'radar' as const,
    color: Colors.accent,
    tag: 'RECOGNIZE DIGITAL THREATS',
    title: 'Spot Phishing, Scams & Ransomware Early',
    description:
      'Learn practical defensive habits for phishing, passkeys & MFA, Wi-Fi protection, web security, and incident containment.',
  },
  {
    icon: 'file-certificate-outline' as const,
    color: '#38BDF8',
    tag: 'TRANSPARENT CITATIONS',
    title: 'Ask Questions. Inspect Real Sources.',
    description:
      'Consult exact document references and official links behind every response — built strictly for educational, defensive cybersecurity.',
  },
];

export const OnboardingScreen: React.FC = () => {
  const { completeOnboarding } = useAuth();
  const [step, setStep] = useState(0);
  const current = SLIDES[step];

  const handleNext = async () => {
    if (step < SLIDES.length - 1) {
      setStep(step + 1);
    } else {
      await completeOnboarding();
    }
  };

  return (
    <SafeAreaView style={styles.container}>
      <View style={styles.topRow}>
        <Text style={styles.brand}>CYBERGUARD AI</Text>
        <TouchableOpacity onPress={completeOnboarding}>
          <Text style={styles.skip}>Skip</Text>
        </TouchableOpacity>
      </View>

      <View style={styles.center}>
        <View style={[styles.iconCircle, { borderColor: current.color }]}>
          <MaterialCommunityIcons name={current.icon} size={56} color={current.color} />
        </View>
        <Text style={[styles.tag, { color: current.color }]}>{current.tag}</Text>
        <Text style={styles.title}>{current.title}</Text>
        <Text style={styles.description}>{current.description}</Text>
      </View>

      <View style={styles.footer}>
        <View style={styles.dots}>
          {SLIDES.map((_, idx) => (
            <View
              key={idx}
              style={[styles.dot, idx === step && styles.dotActive]}
            />
          ))}
        </View>
        <CyberButton
          title={step === SLIDES.length - 1 ? 'Get Started' : 'Continue'}
          onPress={handleNext}
        />
      </View>
    </SafeAreaView>
  );
};

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: Colors.background,
    padding: Spacing.lg,
    justifyContent: 'space-between',
  },
  topRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  brand: {
    color: Colors.primary,
    fontWeight: '800',
    fontSize: 13,
    letterSpacing: 1.5,
  },
  skip: {
    color: Colors.textSecondary,
    fontSize: 14,
    fontWeight: '600',
  },
  center: {
    alignItems: 'center',
    paddingHorizontal: Spacing.sm,
  },
  iconCircle: {
    width: 118,
    height: 118,
    borderRadius: 34,
    backgroundColor: Colors.surface,
    borderWidth: 1.5,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: 28,
  },
  tag: {
    fontSize: 11.5,
    fontWeight: '800',
    letterSpacing: 1.4,
    marginBottom: 10,
  },
  title: {
    color: Colors.textPrimary,
    fontSize: 25,
    fontWeight: '800',
    textAlign: 'center',
    lineHeight: 32,
    marginBottom: 14,
  },
  description: {
    color: Colors.textSecondary,
    fontSize: 15,
    textAlign: 'center',
    lineHeight: 23,
  },
  footer: {
    gap: 20,
  },
  dots: {
    flexDirection: 'row',
    justifyContent: 'center',
    gap: 8,
  },
  dot: {
    width: 8,
    height: 8,
    borderRadius: Radii.pill,
    backgroundColor: Colors.surfaceBorder,
  },
  dotActive: {
    width: 26,
    backgroundColor: Colors.primary,
  },
});
