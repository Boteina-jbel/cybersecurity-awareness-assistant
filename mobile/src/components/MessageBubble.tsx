import React from 'react';
import { View, Text, TouchableOpacity, StyleSheet } from 'react-native';
import { Ionicons, MaterialCommunityIcons } from '@expo/vector-icons';
import * as Clipboard from 'expo-clipboard';
import { ChatMessage, Citation, FeedbackRating } from '../types/api';
import { Colors, Radii, Spacing } from '../theme/colors';
import { MarkdownText } from './MarkdownText';

interface Props {
  message: ChatMessage;
  onSelectCitation: (citation: Citation) => void;
  onFeedback: (messageId: string, rating: FeedbackRating) => void;
  onRetry?: () => void;
}

export const MessageBubble: React.FC<Props> = ({
  message,
  onSelectCitation,
  onFeedback,
  onRetry,
}) => {
  const isUser = message.role === 'USER';

  const copyAnswer = async () => {
    await Clipboard.setStringAsync(message.content);
  };

  if (isUser) {
    return (
      <View style={styles.userRow}>
        <View style={styles.userBubble}>
          <MarkdownText content={message.content} isUser />
        </View>
      </View>
    );
  }

  const trustBadge =
    message.status === 'REFUSED_SAFETY'
      ? { label: 'DEFENSIVE GUARDRAIL', color: Colors.danger, bg: Colors.dangerSoft, icon: 'shield-alert-outline' as const }
      : message.grounded
        ? { label: 'VERIFIED RAG SOURCES', color: Colors.accent, bg: Colors.accentSoft, icon: 'shield-check-outline' as const }
        : { label: 'INSUFFICIENT CONTEXT', color: Colors.warning, bg: Colors.warningSoft, icon: 'alert-circle-outline' as const };

  return (
    <View style={styles.assistantRow}>
      <View style={styles.assistantBubble}>
        <View style={styles.badgeRow}>
          <View style={[styles.trustPill, { backgroundColor: trustBadge.bg }]}>
            <MaterialCommunityIcons name={trustBadge.icon} size={13} color={trustBadge.color} />
            <Text style={[styles.trustLabel, { color: trustBadge.color }]}>{trustBadge.label}</Text>
          </View>
        </View>

        <MarkdownText content={message.content} />

        {message.citations && message.citations.length > 0 && (
          <View style={styles.citationsBox}>
            <Text style={styles.citationsHeader}>Sources ({message.citations.length})</Text>
            <View style={styles.citationChips}>
              {message.citations.map((c, index) => (
                <TouchableOpacity
                  key={`${c.documentCode}-${index}`}
                  style={styles.citationChip}
                  onPress={() => onSelectCitation(c)}
                  activeOpacity={0.8}
                >
                  <MaterialCommunityIcons name="book-open-variant" size={13} color={Colors.primary} />
                  <Text style={styles.citationChipText} numberOfLines={1}>
                    {c.documentCode} · {c.organization}
                  </Text>
                </TouchableOpacity>
              ))}
            </View>
          </View>
        )}

        <View style={styles.actionRow}>
          <TouchableOpacity style={styles.actionBtn} onPress={copyAnswer}>
            <Ionicons name="copy-outline" size={15} color={Colors.textSecondary} />
            <Text style={styles.actionLabel}>Copy</Text>
          </TouchableOpacity>

          {onRetry && (
            <TouchableOpacity style={styles.actionBtn} onPress={onRetry}>
              <Ionicons name="refresh-outline" size={15} color={Colors.textSecondary} />
              <Text style={styles.actionLabel}>Retry</Text>
            </TouchableOpacity>
          )}

          <View style={styles.feedbackGroup}>
            <TouchableOpacity
              style={[
                styles.iconBtn,
                message.userFeedback === 'HELPFUL' && styles.feedbackActiveGood,
              ]}
              onPress={() => onFeedback(message.id, 'HELPFUL')}
            >
              <Ionicons
                name="thumbs-up-outline"
                size={15}
                color={message.userFeedback === 'HELPFUL' ? Colors.accent : Colors.textSecondary}
              />
            </TouchableOpacity>
            <TouchableOpacity
              style={[
                styles.iconBtn,
                message.userFeedback === 'NOT_HELPFUL' && styles.feedbackActiveBad,
              ]}
              onPress={() => onFeedback(message.id, 'NOT_HELPFUL')}
            >
              <Ionicons
                name="thumbs-down-outline"
                size={15}
                color={message.userFeedback === 'NOT_HELPFUL' ? Colors.danger : Colors.textSecondary}
              />
            </TouchableOpacity>
          </View>
        </View>
      </View>
    </View>
  );
};

const styles = StyleSheet.create({
  userRow: {
    alignItems: 'flex-end',
    marginBottom: Spacing.md,
  },
  userBubble: {
    maxWidth: '84%',
    backgroundColor: Colors.primary,
    borderRadius: Radii.lg,
    borderBottomRightRadius: 4,
    paddingHorizontal: 14,
    paddingVertical: 11,
  },
  assistantRow: {
    alignItems: 'flex-start',
    marginBottom: Spacing.md,
  },
  assistantBubble: {
    width: '94%',
    backgroundColor: Colors.surface,
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
    borderRadius: Radii.lg,
    borderTopLeftRadius: 4,
    padding: 14,
  },
  badgeRow: {
    flexDirection: 'row',
    marginBottom: 8,
  },
  trustPill: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    paddingHorizontal: 9,
    paddingVertical: 3,
    borderRadius: Radii.pill,
  },
  trustLabel: {
    fontSize: 10.5,
    fontWeight: '700',
    letterSpacing: 0.4,
  },
  citationsBox: {
    marginTop: 10,
    paddingTop: 10,
    borderTopWidth: 1,
    borderTopColor: Colors.surfaceBorder,
  },
  citationsHeader: {
    color: Colors.textSecondary,
    fontSize: 11.5,
    fontWeight: '700',
    marginBottom: 6,
    textTransform: 'uppercase',
    letterSpacing: 0.5,
  },
  citationChips: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 6,
  },
  citationChip: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    backgroundColor: Colors.primarySoft,
    borderWidth: 1,
    borderColor: 'rgba(0, 212, 255, 0.3)',
    borderRadius: Radii.pill,
    paddingHorizontal: 10,
    paddingVertical: 5,
    maxWidth: '100%',
  },
  citationChipText: {
    color: Colors.primary,
    fontSize: 12,
    fontWeight: '600',
    flexShrink: 1,
  },
  actionRow: {
    flexDirection: 'row',
    alignItems: 'center',
    marginTop: 10,
    paddingTop: 8,
    borderTopWidth: 1,
    borderTopColor: 'rgba(28, 59, 94, 0.5)',
    gap: 14,
  },
  actionBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
  },
  actionLabel: {
    color: Colors.textSecondary,
    fontSize: 12,
  },
  feedbackGroup: {
    flexDirection: 'row',
    marginLeft: 'auto',
    gap: 8,
  },
  iconBtn: {
    padding: 5,
    borderRadius: Radii.sm,
    backgroundColor: Colors.surfaceElevated,
  },
  feedbackActiveGood: {
    backgroundColor: Colors.accentSoft,
  },
  feedbackActiveBad: {
    backgroundColor: Colors.dangerSoft,
  },
});
