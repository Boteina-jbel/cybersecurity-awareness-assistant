import React from 'react';
import {
  Modal,
  View,
  Text,
  TouchableOpacity,
  StyleSheet,
  Linking,
  ScrollView,
} from 'react-native';
import { Ionicons, MaterialCommunityIcons } from '@expo/vector-icons';
import { Citation } from '../types/api';
import { Colors, Radii, Spacing } from '../theme/colors';
import { CyberButton } from './CyberButton';

interface Props {
  citation: Citation | null;
  onClose: () => void;
}

export const CitationModal: React.FC<Props> = ({ citation, onClose }) => {
  if (!citation) return null;

  const pct = Math.round(citation.relevanceScore * 100);

  const openSource = async () => {
    try {
      const canOpen = await Linking.canOpenURL(citation.originalUrl);
      if (canOpen) {
        await Linking.openURL(citation.originalUrl);
      }
    } catch {
      // Ignore malformed OS handler
    }
  };

  return (
    <Modal visible={Boolean(citation)} transparent animationType="slide" onRequestClose={onClose}>
      <View style={styles.backdrop}>
        <View style={styles.sheet}>
          <View style={styles.header}>
            <View style={styles.badge}>
              <MaterialCommunityIcons name="file-certificate-outline" size={16} color={Colors.accent} />
              <Text style={styles.badgeText}>{citation.documentCode}</Text>
            </View>
            <TouchableOpacity onPress={onClose} hitSlop={10}>
              <Ionicons name="close" size={24} color={Colors.textSecondary} />
            </TouchableOpacity>
          </View>

          <ScrollView style={styles.body} showsVerticalScrollIndicator={false}>
            <Text style={styles.title}>{citation.title}</Text>

            <View style={styles.metaCard}>
              <View style={styles.metaRow}>
                <Text style={styles.metaLabel}>Organization</Text>
                <Text style={styles.metaValue}>{citation.organization}</Text>
              </View>
              <View style={styles.metaRow}>
                <Text style={styles.metaLabel}>Location</Text>
                <Text style={styles.metaValue}>{citation.pageOrSection || 'Document excerpt'}</Text>
              </View>
              <View style={styles.metaRow}>
                <Text style={styles.metaLabel}>Semantic Match</Text>
                <Text style={[styles.metaValue, { color: Colors.accent }]}>{pct}% similarity</Text>
              </View>
            </View>

            <Text style={styles.urlLabel}>Official Reference URL</Text>
            <Text style={styles.urlText} selectable>
              {citation.originalUrl}
            </Text>
          </ScrollView>

          <CyberButton title="Open Official Source" onPress={openSource} />
        </View>
      </View>
    </Modal>
  );
};

const styles = StyleSheet.create({
  backdrop: {
    flex: 1,
    backgroundColor: 'rgba(2, 8, 18, 0.78)',
    justifyContent: 'flex-end',
  },
  sheet: {
    backgroundColor: Colors.surface,
    borderTopLeftRadius: Radii.lg,
    borderTopRightRadius: Radii.lg,
    borderTopWidth: 1,
    borderColor: Colors.surfaceBorder,
    padding: Spacing.lg,
    maxHeight: '75%',
  },
  header: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: Spacing.md,
  },
  badge: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    backgroundColor: Colors.accentSoft,
    paddingHorizontal: 10,
    paddingVertical: 5,
    borderRadius: Radii.pill,
  },
  badgeText: {
    color: Colors.accent,
    fontWeight: '700',
    fontSize: 12,
  },
  body: {
    marginBottom: Spacing.lg,
  },
  title: {
    color: Colors.textPrimary,
    fontSize: 18,
    fontWeight: '700',
    lineHeight: 24,
    marginBottom: Spacing.md,
  },
  metaCard: {
    backgroundColor: Colors.background,
    borderRadius: Radii.md,
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
    padding: Spacing.md,
    gap: 10,
    marginBottom: Spacing.md,
  },
  metaRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    gap: 12,
  },
  metaLabel: {
    color: Colors.textSecondary,
    fontSize: 13,
  },
  metaValue: {
    color: Colors.textPrimary,
    fontSize: 13,
    fontWeight: '600',
    flexShrink: 1,
    textAlign: 'right',
  },
  urlLabel: {
    color: Colors.textSecondary,
    fontSize: 12,
    marginBottom: 4,
  },
  urlText: {
    color: Colors.primary,
    fontSize: 12.5,
    lineHeight: 18,
  },
});
