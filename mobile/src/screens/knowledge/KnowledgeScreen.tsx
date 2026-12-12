import React, { useCallback, useState } from 'react';
import {
  View,
  Text,
  StyleSheet,
  ScrollView,
  TouchableOpacity,
  ActivityIndicator,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { useFocusEffect, useNavigation } from '@react-navigation/native';
import { Ionicons, MaterialCommunityIcons } from '@expo/vector-icons';
import { Colors, Radii, Spacing } from '../../theme/colors';
import { useAuth } from '../../contexts/AuthContext';
import { knowledgeService } from '../../services/knowledge/knowledgeService';
import { CategoryOverview } from '../../types/api';

const ICON_MAP: Record<string, keyof typeof MaterialCommunityIcons.glyphMap> = {
  'mail-alert': 'email-alert-outline',
  'shield-key': 'shield-key-outline',
  'bug-shield': 'shield-bug-outline',
  'code-lock': 'code-braces-box',
  'wifi-lock': 'wifi-lock',
  radar: 'radar',
};

export const KnowledgeScreen: React.FC = () => {
  const { user } = useAuth();
  const navigation = useNavigation<any>();
  const lang = user?.preferredLanguage ?? 'en';

  const [categories, setCategories] = useState<CategoryOverview[]>([]);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    try {
      const data = await knowledgeService.getCategories(lang);
      setCategories(data);
    } finally {
      setLoading(false);
    }
  }, [lang]);

  useFocusEffect(
    useCallback(() => {
      load();
    }, [load])
  );

  return (
    <SafeAreaView style={styles.safe}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <Text style={styles.title}>
          {lang === 'fr' ? 'Base de Connaissances' : 'Cybersecurity Knowledge'}
        </Text>
        <Text style={styles.subtitle}>
          {lang === 'fr'
            ? 'Explorez les 6 domaines indexés dans ChromaDB et posez des questions ciblées.'
            : 'Explore all 6 indexed cybersecurity domains and launch targeted RAG queries.'}
        </Text>

        {loading ? (
          <ActivityIndicator size="large" color={Colors.primary} style={{ marginTop: 40 }} />
        ) : (
          categories.map((cat) => (
            <View key={cat.category} style={styles.card}>
              <View style={[styles.accentBar, { backgroundColor: cat.accentColor }]} />
              <View style={styles.cardInner}>
                <View style={styles.cardHeader}>
                  <View style={[styles.iconBox, { backgroundColor: `${cat.accentColor}22` }]}>
                    <MaterialCommunityIcons
                      name={ICON_MAP[cat.icon] ?? 'shield-outline'}
                      size={22}
                      color={cat.accentColor}
                    />
                  </View>
                  <View style={styles.headerText}>
                    <Text style={styles.catTitle}>{cat.title}</Text>
                    <Text style={styles.docCount}>{cat.indexedDocumentCount} verified documents</Text>
                  </View>
                </View>

                <Text style={styles.catDesc}>{cat.description}</Text>

                <View style={styles.promptsBox}>
                  {cat.starterPrompts.map((prompt) => (
                    <TouchableOpacity
                      key={prompt}
                      style={styles.promptLink}
                      onPress={() =>
                        navigation.navigate('Chat', {
                          category: cat.category,
                          initialPrompt: prompt,
                        })
                      }
                    >
                      <Text style={styles.promptLinkText} numberOfLines={2}>
                        {prompt}
                      </Text>
                      <Ionicons name="arrow-forward-circle-outline" size={18} color={cat.accentColor} />
                    </TouchableOpacity>
                  ))}
                </View>
              </View>
            </View>
          ))
        )}
      </ScrollView>
    </SafeAreaView>
  );
};

const styles = StyleSheet.create({
  safe: { flex: 1, backgroundColor: Colors.background },
  scroll: { padding: Spacing.lg, paddingBottom: 30 },
  title: { color: Colors.textPrimary, fontSize: 23, fontWeight: '800' },
  subtitle: { color: Colors.textSecondary, fontSize: 13.5, marginTop: 4, marginBottom: Spacing.lg, lineHeight: 19 },
  card: {
    flexDirection: 'row',
    backgroundColor: Colors.surface,
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
    borderRadius: Radii.lg,
    overflow: 'hidden',
    marginBottom: Spacing.md,
  },
  accentBar: { width: 4 },
  cardInner: { flex: 1, padding: Spacing.md },
  cardHeader: { flexDirection: 'row', alignItems: 'center', gap: 12, marginBottom: 10 },
  iconBox: { width: 42, height: 42, borderRadius: 12, alignItems: 'center', justifyContent: 'center' },
  headerText: { flex: 1 },
  catTitle: { color: Colors.textPrimary, fontSize: 15.5, fontWeight: '700' },
  docCount: { color: Colors.textMuted, fontSize: 11.5, marginTop: 2 },
  catDesc: { color: Colors.textSecondary, fontSize: 13, lineHeight: 19, marginBottom: 12 },
  promptsBox: { gap: 6 },
  promptLink: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 8,
    backgroundColor: Colors.background,
    borderRadius: Radii.sm,
    paddingHorizontal: 10,
    paddingVertical: 9,
  },
  promptLinkText: { color: Colors.textPrimary, fontSize: 12.5, flex: 1 },
});
