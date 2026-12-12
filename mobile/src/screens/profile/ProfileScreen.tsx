import React, { useState } from 'react';
import {
  View,
  Text,
  StyleSheet,
  ScrollView,
  TouchableOpacity,
  Alert,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { useNavigation } from '@react-navigation/native';
import { Ionicons, MaterialCommunityIcons } from '@expo/vector-icons';
import { Colors, Radii, Spacing } from '../../theme/colors';
import { useAuth } from '../../contexts/AuthContext';
import { CyberInput } from '../../components/CyberInput';
import { CyberButton } from '../../components/CyberButton';
import { API_BASE_URL } from '../../constants/config';
import { SupportedLanguage } from '../../types/api';
import { extractApiErrorMessage, validateFullName } from '../../utils/validation';

export const ProfileScreen: React.FC = () => {
  const { user, updateUserProfile, logout } = useAuth();
  const navigation = useNavigation<any>();

  const [fullName, setFullName] = useState(user?.fullName ?? '');
  const [language, setLanguage] = useState<SupportedLanguage>(user?.preferredLanguage ?? 'en');
  const [saving, setSaving] = useState(false);
  const [statusMessage, setStatusMessage] = useState<string | null>(null);

  const isAdmin = user?.role === 'ROLE_ADMIN';

  const handleSave = async () => {
    const err = validateFullName(fullName);
    if (err) {
      Alert.alert('Validation', err);
      return;
    }
    setSaving(true);
    setStatusMessage(null);
    try {
      await updateUserProfile({ fullName, preferredLanguage: language });
      setStatusMessage('Profile & language preferences saved.');
    } catch (e) {
      Alert.alert('Update Failed', extractApiErrorMessage(e));
    } finally {
      setSaving(false);
    }
  };

  const handleLogout = () => {
    Alert.alert('Sign Out', 'Revoke your active session and sign out?', [
      { text: 'Cancel', style: 'cancel' },
      { text: 'Sign Out', style: 'destructive', onPress: () => logout() },
    ]);
  };

  return (
    <SafeAreaView style={styles.safe}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <Text style={styles.title}>Profile & Settings</Text>

        {/* Identity Card */}
        <View style={styles.identityCard}>
          <View style={styles.avatar}>
            <MaterialCommunityIcons
              name={isAdmin ? 'shield-crown-outline' : 'shield-account-outline'}
              size={30}
              color={isAdmin ? Colors.accent : Colors.primary}
            />
          </View>
          <View style={styles.identityInfo}>
            <Text style={styles.name}>{user?.fullName}</Text>
            <Text style={styles.email}>{user?.email}</Text>
            <View style={[styles.roleBadge, isAdmin && styles.adminRoleBadge]}>
              <Text style={[styles.roleText, isAdmin && styles.adminRoleText]}>
                {isAdmin ? 'ADMINISTRATOR' : 'AUTHENTICATED USER'}
              </Text>
            </View>
          </View>
        </View>

        {/* Admin Console Link (Strictly visible to ROLE_ADMIN) */}
        {isAdmin && (
          <TouchableOpacity
            style={styles.adminEntry}
            onPress={() => navigation.navigate('AdminPanel')}
          >
            <View style={styles.adminLeft}>
              <MaterialCommunityIcons name="database-cog-outline" size={24} color={Colors.accent} />
              <View>
                <Text style={styles.adminTitle}>Knowledge Base Admin Console</Text>
                <Text style={styles.adminSub}>Upload docs, trigger ChromaDB ingestion & view stats</Text>
              </View>
            </View>
            <Ionicons name="chevron-forward" size={20} color={Colors.accent} />
          </TouchableOpacity>
        )}

        {/* Preferences Card */}
        <View style={styles.card}>
          <Text style={styles.cardTitle}>Account Preferences</Text>

          <CyberInput
            label="Display Name"
            value={fullName}
            onChangeText={setFullName}
            leftIcon="person-outline"
          />

          <Text style={styles.label}>Assistant Language</Text>
          <View style={styles.langRow}>
            {(['en', 'fr'] as SupportedLanguage[]).map((lang) => (
              <TouchableOpacity
                key={lang}
                style={[styles.langOption, language === lang && styles.langOptionActive]}
                onPress={() => setLanguage(lang)}
              >
                <Text style={[styles.langText, language === lang && styles.langTextActive]}>
                  {lang === 'en' ? 'English (EN)' : 'Français (FR)'}
                </Text>
              </TouchableOpacity>
            ))}
          </View>

          {statusMessage ? <Text style={styles.successText}>{statusMessage}</Text> : null}

          <CyberButton title="Save Changes" onPress={handleSave} loading={saving} />
        </View>

        {/* Connection Diagnostics */}
        <View style={styles.infoCard}>
          <Text style={styles.infoLabel}>Connected Backend API</Text>
          <Text style={styles.infoValue}>{API_BASE_URL}</Text>
          <Text style={styles.infoNote}>
            Tokens stored securely using OS-encrypted Expo SecureStore.
          </Text>
        </View>

        <CyberButton title="Sign Out Securely" variant="danger" onPress={handleLogout} />
      </ScrollView>
    </SafeAreaView>
  );
};

const styles = StyleSheet.create({
  safe: { flex: 1, backgroundColor: Colors.background },
  scroll: { padding: Spacing.lg, paddingBottom: 36, gap: Spacing.md },
  title: { color: Colors.textPrimary, fontSize: 23, fontWeight: '800' },
  identityCard: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 14,
    backgroundColor: Colors.surface,
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
    borderRadius: Radii.lg,
    padding: Spacing.md,
  },
  avatar: {
    width: 58,
    height: 58,
    borderRadius: 18,
    backgroundColor: Colors.primarySoft,
    alignItems: 'center',
    justifyContent: 'center',
  },
  identityInfo: { flex: 1 },
  name: { color: Colors.textPrimary, fontSize: 17, fontWeight: '700' },
  email: { color: Colors.textSecondary, fontSize: 13, marginTop: 2 },
  roleBadge: {
    alignSelf: 'flex-start',
    marginTop: 7,
    backgroundColor: Colors.primarySoft,
    paddingHorizontal: 9,
    paddingVertical: 3,
    borderRadius: Radii.pill,
  },
  adminRoleBadge: { backgroundColor: Colors.accentSoft },
  roleText: { color: Colors.primary, fontSize: 10.5, fontWeight: '800', letterSpacing: 0.6 },
  adminRoleText: { color: Colors.accent },
  adminEntry: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    backgroundColor: 'rgba(0, 229, 168, 0.08)',
    borderWidth: 1,
    borderColor: 'rgba(0, 229, 168, 0.35)',
    borderRadius: Radii.lg,
    padding: Spacing.md,
  },
  adminLeft: { flexDirection: 'row', alignItems: 'center', gap: 12, flex: 1 },
  adminTitle: { color: Colors.accent, fontSize: 14.5, fontWeight: '800' },
  adminSub: { color: Colors.textSecondary, fontSize: 12, marginTop: 2 },
  card: {
    backgroundColor: Colors.surface,
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
    borderRadius: Radii.lg,
    padding: Spacing.md,
  },
  cardTitle: { color: Colors.textPrimary, fontSize: 16, fontWeight: '700', marginBottom: 12 },
  label: { color: Colors.textSecondary, fontSize: 13, fontWeight: '600', marginBottom: 8 },
  langRow: { flexDirection: 'row', gap: 10, marginBottom: Spacing.md },
  langOption: {
    flex: 1,
    paddingVertical: 11,
    borderRadius: Radii.md,
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
    backgroundColor: Colors.background,
    alignItems: 'center',
  },
  langOptionActive: { borderColor: Colors.primary, backgroundColor: Colors.primarySoft },
  langText: { color: Colors.textSecondary, fontWeight: '600' },
  langTextActive: { color: Colors.primary },
  successText: { color: Colors.accent, fontSize: 12.5, fontWeight: '600', marginBottom: 10 },
  infoCard: {
    backgroundColor: Colors.surface,
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
    borderRadius: Radii.md,
    padding: Spacing.md,
  },
  infoLabel: { color: Colors.textSecondary, fontSize: 12, fontWeight: '600' },
  infoValue: { color: Colors.primary, fontSize: 13, fontFamily: 'monospace', marginTop: 4 },
  infoNote: { color: Colors.textMuted, fontSize: 11.5, marginTop: 6 },
});
