import React, { useCallback, useState } from 'react';
import {
  View,
  Text,
  StyleSheet,
  FlatList,
  TextInput,
  TouchableOpacity,
  Alert,
  ActivityIndicator,
  RefreshControl,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { useFocusEffect, useNavigation } from '@react-navigation/native';
import { Ionicons } from '@expo/vector-icons';
import { Colors, Radii, Spacing } from '../../theme/colors';
import { chatService } from '../../services/chat/chatService';
import { ConversationSummary } from '../../types/api';
import { extractApiErrorMessage } from '../../utils/validation';

export const HistoryScreen: React.FC = () => {
  const navigation = useNavigation<any>();
  const [conversations, setConversations] = useState<ConversationSummary[]>([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadConversations = useCallback(async (query = '') => {
    setError(null);
    try {
      const page = await chatService.listConversations(query, 0, 30);
      setConversations(page.content);
    } catch (err) {
      setError(extractApiErrorMessage(err, 'Failed to load conversation history.'));
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      loadConversations(search);
    }, [loadConversations, search])
  );

  const confirmDelete = (conv: ConversationSummary) => {
    Alert.alert(
      'Delete Conversation',
      `Permanently delete "${conv.title}" and its messages?`,
      [
        { text: 'Cancel', style: 'cancel' },
        {
          text: 'Delete',
          style: 'destructive',
          onPress: async () => {
            try {
              await chatService.deleteConversation(conv.id);
              setConversations((prev) => prev.filter((c) => c.id !== conv.id));
            } catch (err) {
              setError(extractApiErrorMessage(err, 'Could not delete conversation.'));
            }
          },
        },
      ]
    );
  };

  return (
    <SafeAreaView style={styles.safe}>
      <View style={styles.header}>
        <Text style={styles.title}>Conversation History</Text>
        <View style={styles.searchBox}>
          <Ionicons name="search-outline" size={18} color={Colors.textMuted} />
          <TextInput
            style={styles.searchInput}
            placeholder="Search conversations..."
            placeholderTextColor={Colors.textMuted}
            value={search}
            onChangeText={(txt) => {
              setSearch(txt);
              loadConversations(txt);
            }}
          />
          {search ? (
            <TouchableOpacity
              onPress={() => {
                setSearch('');
                loadConversations('');
              }}
            >
              <Ionicons name="close-circle" size={18} color={Colors.textMuted} />
            </TouchableOpacity>
          ) : null}
        </View>
      </View>

      {error ? (
        <View style={styles.errorBox}>
          <Text style={styles.errorText}>{error}</Text>
        </View>
      ) : null}

      {loading ? (
        <View style={styles.center}>
          <ActivityIndicator size="large" color={Colors.primary} />
        </View>
      ) : (
        <FlatList
          data={conversations}
          keyExtractor={(item) => item.id}
          contentContainerStyle={styles.list}
          refreshControl={
            <RefreshControl
              refreshing={refreshing}
              onRefresh={() => {
                setRefreshing(true);
                loadConversations(search);
              }}
              tintColor={Colors.primary}
            />
          }
          ListEmptyComponent={
            <View style={styles.center}>
              <Ionicons name="chatbubbles-outline" size={44} color={Colors.textMuted} />
              <Text style={styles.emptyTitle}>No conversations yet</Text>
              <Text style={styles.emptySub}>
                Ask CyberGuard AI a cybersecurity question to start building your history.
              </Text>
            </View>
          }
          renderItem={({ item }) => (
            <TouchableOpacity
              style={styles.card}
              onPress={() => navigation.navigate('Chat', { conversationId: item.id })}
            >
              <View style={styles.cardBody}>
                <Text style={styles.convTitle} numberOfLines={1}>
                  {item.title}
                </Text>
                <Text style={styles.convPreview} numberOfLines={2}>
                  {item.lastMessagePreview || 'Empty conversation'}
                </Text>
                <Text style={styles.convMeta}>
                  {item.messageCount} messages · {item.language.toUpperCase()}
                </Text>
              </View>
              <TouchableOpacity
                style={styles.deleteBtn}
                onPress={() => confirmDelete(item)}
                hitSlop={10}
              >
                <Ionicons name="trash-outline" size={19} color={Colors.danger} />
              </TouchableOpacity>
            </TouchableOpacity>
          )}
        />
      )}
    </SafeAreaView>
  );
};

const styles = StyleSheet.create({
  safe: { flex: 1, backgroundColor: Colors.background },
  header: { padding: Spacing.lg, paddingBottom: Spacing.sm },
  title: { color: Colors.textPrimary, fontSize: 23, fontWeight: '800', marginBottom: 12 },
  searchBox: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    backgroundColor: Colors.surface,
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
    borderRadius: Radii.md,
    paddingHorizontal: 12,
  },
  searchInput: { flex: 1, color: Colors.textPrimary, paddingVertical: 11, fontSize: 14.5 },
  errorBox: { marginHorizontal: Spacing.lg, padding: 10, backgroundColor: Colors.dangerSoft, borderRadius: Radii.sm },
  errorText: { color: Colors.danger, fontSize: 12.5 },
  list: { padding: Spacing.lg, paddingTop: Spacing.sm, flexGrow: 1 },
  center: { flex: 1, alignItems: 'center', justifyContent: 'center', paddingTop: 60 },
  emptyTitle: { color: Colors.textPrimary, fontSize: 17, fontWeight: '700', marginTop: 12 },
  emptySub: { color: Colors.textSecondary, fontSize: 13.5, textAlign: 'center', marginTop: 6 },
  card: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: Colors.surface,
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
    borderRadius: Radii.md,
    padding: 14,
    marginBottom: 10,
    gap: 10,
  },
  cardBody: { flex: 1 },
  convTitle: { color: Colors.textPrimary, fontSize: 15, fontWeight: '700' },
  convPreview: { color: Colors.textSecondary, fontSize: 12.5, marginTop: 4, lineHeight: 17 },
  convMeta: { color: Colors.textMuted, fontSize: 11, marginTop: 6, fontWeight: '600' },
  deleteBtn: { padding: 8, borderRadius: Radii.sm, backgroundColor: Colors.dangerSoft },
});
