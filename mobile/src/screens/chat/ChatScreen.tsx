import React, { useEffect, useRef, useState } from 'react';
import {
  View,
  Text,
  StyleSheet,
  FlatList,
  TextInput,
  TouchableOpacity,
  KeyboardAvoidingView,
  Platform,
  ActivityIndicator,
  ScrollView,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { useRoute } from '@react-navigation/native';
import { Ionicons, MaterialCommunityIcons } from '@expo/vector-icons';
import { Colors, Radii, Spacing } from '../../theme/colors';
import { useAuth } from '../../contexts/AuthContext';
import { chatService } from '../../services/chat/chatService';
import {
  ChatMessage,
  Citation,
  DocumentCategory,
  FeedbackRating,
} from '../../types/api';
import { MessageBubble } from '../../components/MessageBubble';
import { CitationModal } from '../../components/CitationModal';
import { extractApiErrorMessage, validateQuestion } from '../../utils/validation';

interface ChatRouteParams {
  conversationId?: string;
  initialPrompt?: string;
  category?: DocumentCategory;
}

const CATEGORY_FILTERS: Array<{ key: DocumentCategory | null; label: string }> = [
  { key: null, label: 'All Topics' },
  { key: 'PHISHING_SOCIAL_ENGINEERING', label: 'Phishing' },
  { key: 'PASSWORDS_AUTHENTICATION', label: 'Auth & MFA' },
  { key: 'MALWARE_RANSOMWARE', label: 'Ransomware' },
  { key: 'WEB_APPLICATION_SECURITY', label: 'Web Sec' },
  { key: 'NETWORK_DATA_SECURITY', label: 'Network & PII' },
  { key: 'CYBERSECURITY_AWARENESS_BEST_PRACTICES', label: 'Frameworks' },
];

export const ChatScreen: React.FC = () => {
  const { user } = useAuth();
  const route = useRoute();
  const params = (route.params as ChatRouteParams | undefined) ?? {};
  const lang = user?.preferredLanguage ?? 'en';

  const [conversationId, setConversationId] = useState<string | null>(params.conversationId ?? null);
  const [selectedCategory, setSelectedCategory] = useState<DocumentCategory | null>(params.category ?? null);
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [input, setInput] = useState('');
  const [sending, setSending] = useState(false);
  const [loadingHistory, setLoadingHistory] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [lastUserQuestion, setLastUserQuestion] = useState<string | null>(null);
  const [activeCitation, setActiveCitation] = useState<Citation | null>(null);

  const flatListRef = useRef<FlatList<ChatMessage>>(null);

  useEffect(() => {
    if (params.category !== undefined) {
      setSelectedCategory(params.category ?? null);
    }
    if (params.conversationId) {
      setConversationId(params.conversationId);
      loadConversationMessages(params.conversationId);
    } else if (params.initialPrompt) {
      setConversationId(null);
      setMessages([]);
      setInput(params.initialPrompt);
    }
  }, [params.conversationId, params.initialPrompt, params.category]);

  const loadConversationMessages = async (convId: string) => {
    setLoadingHistory(true);
    setErrorMsg(null);
    try {
      const data = await chatService.getMessages(convId);
      setMessages(data);
    } catch (err) {
      setErrorMsg(extractApiErrorMessage(err, 'Failed to load conversation messages.'));
    } finally {
      setLoadingHistory(false);
    }
  };

  const startNewChat = () => {
    setConversationId(null);
    setMessages([]);
    setErrorMsg(null);
    setLastUserQuestion(null);
  };

  const sendQuestion = async (questionText?: string) => {
    const textToSend = (questionText ?? input).trim();
    const validationErr = validateQuestion(textToSend);
    if (validationErr) {
      setErrorMsg(validationErr);
      return;
    }

    setErrorMsg(null);
    setLastUserQuestion(textToSend);
    if (!questionText) setInput('');

    const optimisticUserMsg: ChatMessage = {
      id: `temp-${Date.now()}`,
      role: 'USER',
      content: textToSend,
      grounded: false,
      citations: [],
      createdAt: new Date().toISOString(),
    };
    setMessages((prev) => [...prev, optimisticUserMsg]);
    setSending(true);

    try {
      const resp = await chatService.ask({
        question: textToSend,
        conversationId,
        category: selectedCategory,
        language: lang,
      });

      setConversationId(resp.conversationId);
      const assistantMsg: ChatMessage = {
        id: resp.assistantMessageId,
        role: 'ASSISTANT',
        content: resp.answer,
        grounded: resp.grounded,
        status: resp.status,
        modelUsed: resp.modelUsed,
        citations: resp.citations,
        createdAt: resp.createdAt,
      };

      setMessages((prev) => [
        ...prev.map((m) => (m.id === optimisticUserMsg.id ? { ...m, id: resp.userMessageId } : m)),
        assistantMsg,
      ]);
    } catch (err) {
      setErrorMsg(extractApiErrorMessage(err, 'Unable to reach CyberGuard RAG service.'));
    } finally {
      setSending(false);
    }
  };

  const handleFeedback = async (messageId: string, rating: FeedbackRating) => {
    try {
      await chatService.submitFeedback(messageId, rating);
      setMessages((prev) =>
        prev.map((m) => (m.id === messageId ? { ...m, userFeedback: rating } : m))
      );
    } catch {
      // Ignore silent feedback failure
    }
  };

  const quickStarters =
    lang === 'fr'
      ? [
          'Comment reconnaître un e-mail de phishing ?',
          'Que faire en cas de rançongiciel ?',
          'Comment prévenir l’injection SQL ?',
        ]
      : [
          'How does phishing-resistant MFA work?',
          'How do prepared statements prevent SQL injection?',
          'What are the 6 functions of NIST CSF 2.0?',
        ];

  return (
    <SafeAreaView style={styles.safe} edges={['top']}>
      {/* Top Bar */}
      <View style={styles.header}>
        <View style={styles.headerLeft}>
          <MaterialCommunityIcons name="shield-lock-outline" size={22} color={Colors.primary} />
          <View>
            <Text style={styles.headerTitle}>CyberGuard RAG</Text>
            <Text style={styles.headerSub}>Grounded in CISA · NIST · OWASP · ENISA</Text>
          </View>
        </View>
        <TouchableOpacity style={styles.newChatBtn} onPress={startNewChat}>
          <Ionicons name="add-circle-outline" size={18} color={Colors.primary} />
          <Text style={styles.newChatText}>New</Text>
        </TouchableOpacity>
      </View>

      {/* Optional Category Metadata Filter */}
      <View style={styles.filterWrap}>
        <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.filterRow}>
          {CATEGORY_FILTERS.map((f) => {
            const active = selectedCategory === f.key;
            return (
              <TouchableOpacity
                key={f.label}
                style={[styles.filterChip, active && styles.filterChipActive]}
                onPress={() => setSelectedCategory(f.key)}
              >
                <Text style={[styles.filterLabel, active && styles.filterLabelActive]}>
                  {f.label}
                </Text>
              </TouchableOpacity>
            );
          })}
        </ScrollView>
      </View>

      <KeyboardAvoidingView
        style={styles.flex}
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
        keyboardVerticalOffset={80}
      >
        {loadingHistory ? (
          <View style={styles.centerState}>
            <ActivityIndicator size="large" color={Colors.primary} />
            <Text style={styles.mutedText}>Loading conversation...</Text>
          </View>
        ) : messages.length === 0 ? (
          <View style={styles.emptyState}>
            <View style={styles.emptyIcon}>
              <MaterialCommunityIcons name="shield-search" size={40} color={Colors.primary} />
            </View>
            <Text style={styles.emptyTitle}>
              {lang === 'fr' ? 'Assistant Cybersécurité RAG' : 'Ask a Defensive Security Question'}
            </Text>
            <Text style={styles.emptyDesc}>
              {lang === 'fr'
                ? 'Vos questions interrogent ChromaDB pour extraire des passages vérifiés avant toute réponse.'
                : 'Your question is embedded and matched against official security guides in ChromaDB before generating a cited response.'}
            </Text>
            <View style={styles.starters}>
              {quickStarters.map((q) => (
                <TouchableOpacity key={q} style={styles.starterBtn} onPress={() => sendQuestion(q)}>
                  <Text style={styles.starterText}>{q}</Text>
                  <Ionicons name="arrow-up-circle-outline" size={18} color={Colors.primary} />
                </TouchableOpacity>
              ))}
            </View>
          </View>
        ) : (
          <FlatList
            ref={flatListRef}
            data={messages}
            keyExtractor={(item) => item.id}
            contentContainerStyle={styles.listContent}
            onContentSizeChange={() => flatListRef.current?.scrollToEnd({ animated: true })}
            renderItem={({ item, index }) => (
              <MessageBubble
                message={item}
                onSelectCitation={setActiveCitation}
                onFeedback={handleFeedback}
                onRetry={
                  index === messages.length - 1 && item.role === 'ASSISTANT' && lastUserQuestion
                    ? () => sendQuestion(lastUserQuestion)
                    : undefined
                }
              />
            )}
            ListFooterComponent={
              sending ? (
                <View style={styles.typingBox}>
                  <ActivityIndicator size="small" color={Colors.primary} />
                  <Text style={styles.typingText}>
                    {lang === 'fr'
                      ? 'Recherche sémantique dans ChromaDB et synthèse...'
                      : 'Searching ChromaDB vectors & synthesizing verified answer...'}
                  </Text>
                </View>
              ) : undefined
            }
          />
        )}

        {errorMsg ? (
          <View style={styles.errorStrip}>
            <Text style={styles.errorText}>{errorMsg}</Text>
          </View>
        ) : null}

        {/* Composer */}
        <View style={styles.composer}>
          <TextInput
            style={styles.composerInput}
            placeholder={
              lang === 'fr'
                ? 'Posez une question de cybersécurité...'
                : 'Ask a cybersecurity question...'
            }
            placeholderTextColor={Colors.textMuted}
            value={input}
            onChangeText={setInput}
            multiline
            maxLength={2000}
            editable={!sending}
          />
          <TouchableOpacity
            style={[styles.sendBtn, (!input.trim() || sending) && styles.sendBtnDisabled]}
            onPress={() => sendQuestion()}
            disabled={!input.trim() || sending}
          >
            <Ionicons name="send" size={18} color={Colors.background} />
          </TouchableOpacity>
        </View>
      </KeyboardAvoidingView>

      <CitationModal citation={activeCitation} onClose={() => setActiveCitation(null)} />
    </SafeAreaView>
  );
};

const styles = StyleSheet.create({
  safe: { flex: 1, backgroundColor: Colors.background },
  flex: { flex: 1 },
  header: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingHorizontal: Spacing.md,
    paddingVertical: 10,
    borderBottomWidth: 1,
    borderBottomColor: Colors.surfaceBorder,
    backgroundColor: Colors.surface,
  },
  headerLeft: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  headerTitle: { color: Colors.textPrimary, fontSize: 16, fontWeight: '800' },
  headerSub: { color: Colors.accent, fontSize: 11, fontWeight: '600' },
  newChatBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
    backgroundColor: Colors.primarySoft,
    paddingHorizontal: 10,
    paddingVertical: 6,
    borderRadius: Radii.pill,
  },
  newChatText: { color: Colors.primary, fontSize: 12.5, fontWeight: '700' },
  filterWrap: {
    borderBottomWidth: 1,
    borderBottomColor: Colors.surfaceBorder,
    backgroundColor: Colors.background,
  },
  filterRow: { paddingHorizontal: Spacing.md, paddingVertical: 8, gap: 8 },
  filterChip: {
    paddingHorizontal: 12,
    paddingVertical: 6,
    borderRadius: Radii.pill,
    backgroundColor: Colors.surface,
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
  },
  filterChipActive: {
    backgroundColor: Colors.primarySoft,
    borderColor: Colors.primary,
  },
  filterLabel: { color: Colors.textSecondary, fontSize: 12, fontWeight: '600' },
  filterLabelActive: { color: Colors.primary },
  centerState: { flex: 1, alignItems: 'center', justifyContent: 'center', gap: 10 },
  mutedText: { color: Colors.textSecondary, fontSize: 13.5 },
  emptyState: { flex: 1, justifyContent: 'center', alignItems: 'center', padding: Spacing.lg },
  emptyIcon: {
    width: 72,
    height: 72,
    borderRadius: 22,
    backgroundColor: Colors.primarySoft,
    borderWidth: 1,
    borderColor: 'rgba(0, 212, 255, 0.35)',
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: 14,
  },
  emptyTitle: { color: Colors.textPrimary, fontSize: 19, fontWeight: '800', textAlign: 'center' },
  emptyDesc: {
    color: Colors.textSecondary,
    fontSize: 13.5,
    textAlign: 'center',
    lineHeight: 20,
    marginTop: 6,
    marginBottom: 20,
  },
  starters: { width: '100%', gap: 8 },
  starterBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    backgroundColor: Colors.surface,
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
    borderRadius: Radii.md,
    padding: 13,
    gap: 10,
  },
  starterText: { color: Colors.textPrimary, fontSize: 13.5, flex: 1 },
  listContent: { padding: Spacing.md, paddingBottom: 16 },
  typingBox: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    backgroundColor: Colors.surface,
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
    borderRadius: Radii.md,
    padding: 12,
    marginTop: 4,
  },
  typingText: { color: Colors.textSecondary, fontSize: 12.5, flex: 1 },
  errorStrip: {
    backgroundColor: Colors.dangerSoft,
    paddingHorizontal: Spacing.md,
    paddingVertical: 8,
    borderTopWidth: 1,
    borderTopColor: Colors.danger,
  },
  errorText: { color: Colors.danger, fontSize: 12.5, fontWeight: '600' },
  composer: {
    flexDirection: 'row',
    alignItems: 'flex-end',
    gap: 10,
    padding: Spacing.sm,
    paddingHorizontal: Spacing.md,
    backgroundColor: Colors.surface,
    borderTopWidth: 1,
    borderTopColor: Colors.surfaceBorder,
  },
  composerInput: {
    flex: 1,
    maxHeight: 110,
    color: Colors.textPrimary,
    backgroundColor: Colors.background,
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
    borderRadius: Radii.md,
    paddingHorizontal: 14,
    paddingVertical: 10,
    fontSize: 14.5,
  },
  sendBtn: {
    width: 44,
    height: 44,
    borderRadius: 22,
    backgroundColor: Colors.primary,
    alignItems: 'center',
    justifyContent: 'center',
  },
  sendBtnDisabled: { opacity: 0.45 },
});
