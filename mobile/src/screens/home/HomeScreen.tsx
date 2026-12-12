import React, { useCallback, useState } from 'react';
import {
  View,
  Text,
  StyleSheet,
  ScrollView,
  TouchableOpacity,
  RefreshControl,
  ActivityIndicator,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { useFocusEffect, useNavigation } from '@react-navigation/native';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons, MaterialCommunityIcons } from '@expo/vector-icons';
import { Colors, Radii, Spacing } from '../../theme/colors';
import { useAuth } from '../../contexts/AuthContext';
import { knowledgeService } from '../../services/knowledge/knowledgeService';
import { chatService } from '../../services/chat/chatService';
import {
  CategoryOverview,
  ConversationSummary,
  DailyTip,
  DocumentCategory,
  SuggestedPrompt,
} from '../../types/api';

export const HomeScreen: React.FC = () => {
  const { user } = useAuth();
  const navigation = useNavigation<any>();
  const lang = user?.preferredLanguage ?? 'en';

  const [dailyTip, setDailyTip] = useState<DailyTip | null>(null);
  const [categories, setCategories] = useState<CategoryOverview[]>([]);
  const [prompts, setPrompts] = useState<SuggestedPrompt[]>([]);
  const [recent, setRecent] = useState<ConversationSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);

  const loadDashboard = useCallback(async () => {
    try {
      const [tipData, catData, promptData, convPage] = await Promise.all([
        knowledgeService.getDailyTip(lang),
        knowledgeService.getCategories(lang),
        knowledgeService.getSuggestedPrompts(lang),
        chatService.listConversations('', 0, 3),
      ]);
      setDailyTip(tipData);
      setCategories(catData);
      setPrompts(promptData);
      setRecent(convPage.content);
    } catch {
      // Non-fatal: dashboard still renders Ask AI action cleanly
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [lang]);

  useFocusEffect(
    useCallback(() => {
      loadDashboard();
    }, [loadDashboard])
  );

  const openChat = (params?: { initialPrompt?: string; category?: DocumentCategory; conversationId?: string }) => {
    navigation.navigate('Chat', params ?? {});
  };

  return (
    <SafeAreaView style={styles.safe}>
      <ScrollView
        contentContainerStyle={styles.scroll}
        refreshControl={
          <RefreshControl
            refreshing={refreshing}
            onRefresh={() => {
              setRefreshing(true);
              loadDashboard();
            }}
            tintColor={Colors.primary}
          />
        }
      >
        <View style={styles.topHeader}>
          <View>
            <Text style={styles.greeting}>
              {lang === 'fr' ? 'Bonjour,' : 'Welcome back,'}
            </Text>
            <Text style={styles.userName}>{user?.fullName ?? 'Defender'}</Text>
          </View>
          <View style={styles.statusBadge}>
            <View style={styles.greenDot} />
            <Text style={styles.statusText}>RAG ACTIVE</Text>
          </View>
        </View>

        {/* Primary Ask AI Hero Card */}
        <TouchableOpacity activeOpacity={0.9} onPress={() => openChat()}>
          <LinearGradient
            colors={['#0D2D4E', '#0A1F38']}
            start={{ x: 0, y: 0 }}
            end={{ x: 1, y: 1 }}
            style={styles.heroCard}
          >
            <View style={styles.heroTop}>
              <View style={styles.heroIcon}>
                <MaterialCommunityIcons name="shield-lock-outline" size={26} color={Colors.primary} />
              </View>
              <Text style={styles.heroTag}>CISA · NIST · OWASP · ENISA</Text>
            </View>
            <Text style={styles.heroTitle}>
              {lang === 'fr'
                ? 'Posez une question à CyberGuard AI'
                : 'Ask CyberGuard AI Anything'}
            </Text>
            <Text style={styles.heroSub}>
              {lang === 'fr'
                ? 'Réponses vérifiées avec sources officielles issues de la base de connaissances RAG.'
                : 'Get grounded defensive guidance backed by verified citations from official security guides.'}
            </Text>
            <View style={styles.heroCta}>
              <Text style={styles.heroCtaText}>
                {lang === 'fr' ? 'Démarrer une conversation' : 'Start Grounded Conversation'}
              </Text>
              <Ionicons name="arrow-forward" size={16} color={Colors.background} />
            </View>
          </LinearGradient>
        </TouchableOpacity>

        {loading ? (
          <ActivityIndicator color={Colors.primary} style={{ marginVertical: 24 }} />
        ) : (
          <>
            {/* Daily Security Tip */}
            {dailyTip && (
              <View style={styles.tipCard}>
                <View style={styles.tipHeader}>
                  <MaterialCommunityIcons name="lightbulb-on-outline" size={18} color={Colors.accent} />
                  <Text style={styles.tipBadge}>
                    {lang === 'fr' ? 'CONSEIL SÉCURITÉ DU JOUR' : 'DAILY SECURITY TIP'}
                  </Text>
                </View>
                <Text style={styles.tipTitle}>{dailyTip.title}</Text>
                <Text style={styles.tipBody}>{dailyTip.content}</Text>
                <Text style={styles.tipSource}>Source: {dailyTip.sourceOrganization}</Text>
              </View>
            )}

            {/* Suggested Prompts */}
            <Text style={styles.sectionTitle}>
              {lang === 'fr' ? 'Questions suggérées' : 'Suggested Questions'}
            </Text>
            <ScrollView horizontal showsHorizontalScrollIndicator={false} style={styles.promptScroll}>
              {prompts.map((p, idx) => (
                <TouchableOpacity
                  key={idx}
                  style={styles.promptChip}
                  onPress={() => openChat({ initialPrompt: p.text, category: p.category })}
                >
                  <Ionicons name="sparkles-outline" size={14} color={Colors.primary} />
                  <Text style={styles.promptText} numberOfLines={2}>
                    {p.text}
                  </Text>
                </TouchableOpacity>
              ))}
            </ScrollView>

            {/* Quick Categories */}
            <View style={styles.sectionRow}>
              <Text style={styles.sectionTitle}>
                {lang === 'fr' ? 'Domaines de cybersécurité' : 'Cybersecurity Topics'}
              </Text>
              <TouchableOpacity onPress={() => navigation.navigate('Knowledge')}>
                <Text style={styles.seeAll}>{lang === 'fr' ? 'Tout voir' : 'Explore all'}</Text>
              </TouchableOpacity>
            </View>
            <View style={styles.grid}>
              {categories.map((cat) => (
                <TouchableOpacity
                  key={cat.category}
                  style={styles.catCard}
                  onPress={() => openChat({ category: cat.category, initialPrompt: cat.starterPrompts[0] })}
                >
                  <View style={[styles.catDot, { backgroundColor: cat.accentColor }]} />
                  <Text style={styles.catTitle} numberOfLines={2}>
                    {cat.title}
                  </Text>
                  <Text style={styles.catMeta}>{cat.indexedDocumentCount} docs</Text>
                </TouchableOpacity>
              ))}
            </View>

            {/* Recent Conversations */}
            {recent.length > 0 && (
              <>
                <View style={styles.sectionRow}>
                  <Text style={styles.sectionTitle}>
                    {lang === 'fr' ? 'Conversations récentes' : 'Recent Conversations'}
                  </Text>
                  <TouchableOpacity onPress={() => navigation.navigate('History')}>
                    <Text style={styles.seeAll}>{lang === 'fr' ? 'Historique' : 'View all'}</Text>
                  </TouchableOpacity>
                </View>
                {recent.map((conv) => (
                  <TouchableOpacity
                    key={conv.id}
                    style={styles.recentItem}
                    onPress={() => openChat({ conversationId: conv.id })}
                  >
                    <Ionicons name="chatbubble-ellipses-outline" size={18} color={Colors.primary} />
                    <View style={styles.recentBody}>
                      <Text style={styles.recentTitle} numberOfLines={1}>
                        {conv.title}
                      </Text>
                      <Text style={styles.recentPreview} numberOfLines={1}>
                        {conv.lastMessagePreview}
                      </Text>
                    </View>
                    <Ionicons name="chevron-forward" size={16} color={Colors.textMuted} />
                  </TouchableOpacity>
                ))}
              </>
            )}
          </>
        )}
      </ScrollView>
    </SafeAreaView>
  );
};

const styles = StyleSheet.create({
  safe: { flex: 1, backgroundColor: Colors.background },
  scroll: { padding: Spacing.lg, paddingBottom: 32 },
  topHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: Spacing.lg,
  },
  greeting: { color: Colors.textSecondary, fontSize: 13 },
  userName: { color: Colors.textPrimary, fontSize: 21, fontWeight: '800', marginTop: 2 },
  statusBadge: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    backgroundColor: Colors.accentSoft,
    paddingHorizontal: 10,
    paddingVertical: 5,
    borderRadius: Radii.pill,
  },
  greenDot: { width: 7, height: 7, borderRadius: 4, backgroundColor: Colors.accent },
  statusText: { color: Colors.accent, fontSize: 10.5, fontWeight: '800', letterSpacing: 0.6 },
  heroCard: {
    borderRadius: Radii.lg,
    borderWidth: 1,
    borderColor: 'rgba(0, 212, 255, 0.35)',
    padding: Spacing.lg,
    marginBottom: Spacing.lg,
  },
  heroTop: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', marginBottom: 12 },
  heroIcon: {
    width: 44,
    height: 44,
    borderRadius: 12,
    backgroundColor: Colors.primarySoft,
    alignItems: 'center',
    justifyContent: 'center',
  },
  heroTag: { color: Colors.primary, fontSize: 10.5, fontWeight: '700', letterSpacing: 0.8 },
  heroTitle: { color: Colors.textPrimary, fontSize: 20, fontWeight: '800', marginBottom: 6 },
  heroSub: { color: Colors.textSecondary, fontSize: 13.5, lineHeight: 20, marginBottom: 16 },
  heroCta: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    backgroundColor: Colors.primary,
    borderRadius: Radii.md,
    paddingVertical: 12,
  },
  heroCtaText: { color: Colors.background, fontWeight: '800', fontSize: 14 },
  tipCard: {
    backgroundColor: Colors.surface,
    borderWidth: 1,
    borderColor: 'rgba(0, 229, 168, 0.3)',
    borderRadius: Radii.md,
    padding: Spacing.md,
    marginBottom: Spacing.lg,
  },
  tipHeader: { flexDirection: 'row', alignItems: 'center', gap: 6, marginBottom: 6 },
  tipBadge: { color: Colors.accent, fontSize: 11, fontWeight: '800', letterSpacing: 0.8 },
  tipTitle: { color: Colors.textPrimary, fontSize: 15.5, fontWeight: '700', marginBottom: 5 },
  tipBody: { color: Colors.textSecondary, fontSize: 13.5, lineHeight: 19 },
  tipSource: { color: Colors.textMuted, fontSize: 11.5, marginTop: 8 },
  sectionRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginTop: 6,
    marginBottom: 10,
  },
  sectionTitle: { color: Colors.textPrimary, fontSize: 16, fontWeight: '700', marginBottom: 10 },
  seeAll: { color: Colors.primary, fontSize: 13, fontWeight: '600', marginBottom: 10 },
  promptScroll: { marginBottom: Spacing.lg },
  promptChip: {
    width: 230,
    backgroundColor: Colors.surface,
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
    borderRadius: Radii.md,
    padding: 12,
    marginRight: 10,
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: 8,
  },
  promptText: { color: Colors.textPrimary, fontSize: 13, lineHeight: 18, flex: 1 },
  grid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    justifyContent: 'space-between',
    gap: 10,
    marginBottom: Spacing.lg,
  },
  catCard: {
    width: '48%',
    backgroundColor: Colors.surface,
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
    borderRadius: Radii.md,
    padding: 12,
  },
  catDot: { width: 10, height: 10, borderRadius: 5, marginBottom: 8 },
  catTitle: { color: Colors.textPrimary, fontSize: 13.5, fontWeight: '700', lineHeight: 18 },
  catMeta: { color: Colors.textMuted, fontSize: 11.5, marginTop: 6 },
  recentItem: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    backgroundColor: Colors.surface,
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
    borderRadius: Radii.md,
    padding: 12,
    marginBottom: 8,
  },
  recentBody: { flex: 1 },
  recentTitle: { color: Colors.textPrimary, fontSize: 14, fontWeight: '600' },
  recentPreview: { color: Colors.textSecondary, fontSize: 12, marginTop: 2 },
});
