import React, { useState } from 'react';
import {
  View,
  Text,
  StyleSheet,
  KeyboardAvoidingView,
  Platform,
  ScrollView,
  TouchableOpacity,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { NativeStackScreenProps } from '@react-navigation/native-stack';
import { Colors, Radii, Spacing } from '../../theme/colors';
import { CyberShieldLogo } from '../../components/CyberShieldLogo';
import { CyberInput } from '../../components/CyberInput';
import { CyberButton } from '../../components/CyberButton';
import { useAuth } from '../../contexts/AuthContext';
import { SupportedLanguage } from '../../types/api';
import {
  extractApiErrorMessage,
  validateEmail,
  validateFullName,
  validatePassword,
} from '../../utils/validation';
import { AuthStackParamList } from './LoginScreen';

type Props = NativeStackScreenProps<AuthStackParamList, 'Register'>;

export const RegisterScreen: React.FC<Props> = ({ navigation }) => {
  const { register } = useAuth();
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [language, setLanguage] = useState<SupportedLanguage>('en');
  const [errors, setErrors] = useState<{ name?: string | null; email?: string | null; password?: string | null }>({});
  const [serverError, setServerError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const handleRegister = async () => {
    const nameErr = validateFullName(fullName);
    const emailErr = validateEmail(email);
    const passErr = validatePassword(password);
    setErrors({ name: nameErr, email: emailErr, password: passErr });
    setServerError(null);
    if (nameErr || emailErr || passErr) return;

    setLoading(true);
    try {
      await register(fullName, email, password, language);
    } catch (err) {
      setServerError(extractApiErrorMessage(err, 'Registration failed.'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <SafeAreaView style={styles.safe}>
      <KeyboardAvoidingView
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
        style={styles.flex}
      >
        <ScrollView contentContainerStyle={styles.scroll} keyboardShouldPersistTaps="handled">
          <View style={styles.header}>
            <CyberShieldLogo size={60} />
            <Text style={styles.title}>Create Your Account</Text>
            <Text style={styles.subtitle}>
              Encrypted JWT sessions · Bilingual EN / FR support
            </Text>
          </View>

          {serverError ? (
            <View style={styles.errorBanner}>
              <Text style={styles.errorBannerText}>{serverError}</Text>
            </View>
          ) : null}

          <View style={styles.card}>
            <CyberInput
              label="Full Name"
              placeholder="Enter your full name"
              value={fullName}
              onChangeText={setFullName}
              error={errors.name}
              leftIcon="person-outline"
            />

            <CyberInput
              label="Email Address"
              placeholder="Enter your email address"
              value={email}
              onChangeText={setEmail}
              error={errors.email}
              keyboardType="email-address"
              autoCapitalize="none"
              leftIcon="mail-outline"
            />

            <CyberInput
              label="Password (min. 8 characters)"
              placeholder="Enter a strong password"
              value={password}
              onChangeText={setPassword}
              error={errors.password}
              isPassword
              leftIcon="lock-closed-outline"
            />

            <Text style={styles.langLabel}>Preferred Assistant Language</Text>
            <View style={styles.langRow}>
              {(['en', 'fr'] as SupportedLanguage[]).map((lang) => (
                <TouchableOpacity
                  key={lang}
                  onPress={() => setLanguage(lang)}
                  style={[styles.langBtn, language === lang && styles.langBtnActive]}
                >
                  <Text style={[styles.langText, language === lang && styles.langTextActive]}>
                    {lang === 'en' ? 'English (EN)' : 'Français (FR)'}
                  </Text>
                </TouchableOpacity>
              ))}
            </View>

            <CyberButton title="Create Secure Account" onPress={handleRegister} loading={loading} />
          </View>

          <View style={styles.footerRow}>
            <Text style={styles.footerText}>Already have an account?</Text>
            <TouchableOpacity onPress={() => navigation.goBack()}>
              <Text style={styles.footerLink}> Sign In</Text>
            </TouchableOpacity>
          </View>
        </ScrollView>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
};

const styles = StyleSheet.create({
  safe: { flex: 1, backgroundColor: Colors.background },
  flex: { flex: 1 },
  scroll: { flexGrow: 1, justifyContent: 'center', padding: Spacing.lg },
  header: { alignItems: 'center', marginBottom: Spacing.lg },
  title: { color: Colors.textPrimary, fontSize: 22, fontWeight: '800', marginTop: 14 },
  subtitle: { color: Colors.textSecondary, fontSize: 13, marginTop: 4 },
  errorBanner: {
    backgroundColor: Colors.dangerSoft,
    borderWidth: 1,
    borderColor: Colors.danger,
    borderRadius: Radii.md,
    padding: 12,
    marginBottom: Spacing.md,
  },
  errorBannerText: { color: Colors.danger, fontSize: 13, fontWeight: '600' },
  card: {
    backgroundColor: Colors.surface,
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
    borderRadius: Radii.lg,
    padding: Spacing.lg,
  },
  langLabel: { color: Colors.textSecondary, fontSize: 13, fontWeight: '600', marginBottom: 8 },
  langRow: { flexDirection: 'row', gap: 10, marginBottom: Spacing.lg },
  langBtn: {
    flex: 1,
    paddingVertical: 11,
    borderRadius: Radii.md,
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
    backgroundColor: Colors.background,
    alignItems: 'center',
  },
  langBtnActive: {
    borderColor: Colors.primary,
    backgroundColor: Colors.primarySoft,
  },
  langText: { color: Colors.textSecondary, fontWeight: '600', fontSize: 13.5 },
  langTextActive: { color: Colors.primary },
  footerRow: { flexDirection: 'row', justifyContent: 'center', marginTop: Spacing.lg },
  footerText: { color: Colors.textSecondary, fontSize: 14 },
  footerLink: { color: Colors.primary, fontSize: 14, fontWeight: '700' },
});
