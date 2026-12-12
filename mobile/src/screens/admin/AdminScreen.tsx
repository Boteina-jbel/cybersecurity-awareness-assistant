import React, { useCallback, useState } from 'react';
import {
  View,
  Text,
  StyleSheet,
  ScrollView,
  TouchableOpacity,
  Alert,
  ActivityIndicator,
  RefreshControl,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { useFocusEffect, useNavigation } from '@react-navigation/native';
import { Ionicons, MaterialCommunityIcons } from '@expo/vector-icons';
import * as DocumentPicker from 'expo-document-picker';
import { Colors, Radii, Spacing } from '../../theme/colors';
import { useAuth } from '../../contexts/AuthContext';
import { adminService } from '../../services/admin/adminService';
import { AdminStats, IngestionJob, KnowledgeDocument } from '../../types/api';
import { CyberButton } from '../../components/CyberButton';
import { extractApiErrorMessage } from '../../utils/validation';

export const AdminScreen: React.FC = () => {
  const { user } = useAuth();
  const navigation = useNavigation<any>();

  const [stats, setStats] = useState<AdminStats | null>(null);
  const [docs, setDocs] = useState<KnowledgeDocument[]>([]);
  const [latestJob, setLatestJob] = useState<IngestionJob | null>(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [ingesting, setIngesting] = useState(false);

  const loadAdminData = useCallback(async () => {
    try {
      const [statsRes, docsRes] = await Promise.all([
        adminService.getStats(),
        adminService.listDocuments(0, 50),
      ]);
      setStats(statsRes);
      setDocs(docsRes.content);
      try {
        const jobRes = await adminService.getLatestIngestionStatus();
        setLatestJob(jobRes);
      } catch {
        setLatestJob(null);
      }
    } catch (err) {
      Alert.alert('Admin Error', extractApiErrorMessage(err));
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      if (user?.role === 'ROLE_ADMIN') {
        loadAdminData();
      }
    }, [loadAdminData, user?.role])
  );

  if (user?.role !== 'ROLE_ADMIN') {
    return (
      <SafeAreaView style={styles.safe}>
        <View style={styles.deniedBox}>
          <MaterialCommunityIcons name="shield-off-outline" size={48} color={Colors.danger} />
          <Text style={styles.deniedTitle}>Administrator Access Required</Text>
          <Text style={styles.deniedText}>
            This console is restricted to accounts with ROLE_ADMIN.
          </Text>
          <CyberButton title="Go Back" variant="secondary" onPress={() => navigation.goBack()} />
        </View>
      </SafeAreaView>
    );
  }

  const triggerIngest = async (forceReindex: boolean) => {
    setIngesting(true);
    try {
      const job = await adminService.triggerIngestion(forceReindex);
      setLatestJob(job);
      Alert.alert(
        'Ingestion Started',
        forceReindex
          ? 'Full ChromaDB reindex has been queued.'
          : 'Idempotent corpus ingestion has been queued. Pull down to refresh status.'
      );
    } catch (err) {
      Alert.alert('Ingestion Error', extractApiErrorMessage(err));
    } finally {
      setIngesting(false);
    }
  };

  const handleUpload = async () => {
    try {
      const res = await DocumentPicker.getDocumentAsync({
        type: ['application/pdf', 'text/plain', 'text/html', 'text/markdown', 'application/json', 'text/csv'],
        copyToCacheDirectory: true,
      });
      if (res.canceled || !res.assets?.length) return;
      const asset = res.assets[0];
      await adminService.uploadDocument(
        { uri: asset.uri, name: asset.name, mimeType: asset.mimeType },
        {
          title: asset.name.replace(/\.[^/.]+$/, ''),
          organization: 'Administrator Upload',
          category: 'CYBERSECURITY_AWARENESS_BEST_PRACTICES',
          language: 'en',
          originalUrl: 'https://www.cisa.gov/',
          license: 'Internal Educational Reference',
        }
      );
      Alert.alert('Uploaded & Indexed', `"${asset.name}" was validated and indexed into ChromaDB.`);
      loadAdminData();
    } catch (err) {
      Alert.alert('Upload Failed', extractApiErrorMessage(err));
    }
  };

  const confirmDeleteDoc = (doc: KnowledgeDocument) => {
    Alert.alert(
      'Delete Document & Vectors',
      `Remove "${doc.title}" from PostgreSQL and delete its ${doc.chunkCount} chunks from ChromaDB?`,
      [
        { text: 'Cancel', style: 'cancel' },
        {
          text: 'Delete',
          style: 'destructive',
          onPress: async () => {
            try {
              await adminService.deleteDocument(doc.id);
              loadAdminData();
            } catch (err) {
              Alert.alert('Delete Failed', extractApiErrorMessage(err));
            }
          },
        },
      ]
    );
  };

  return (
    <SafeAreaView style={styles.safe}>
      <View style={styles.topBar}>
        <TouchableOpacity onPress={() => navigation.goBack()} hitSlop={10}>
          <Ionicons name="arrow-back" size={24} color={Colors.textPrimary} />
        </TouchableOpacity>
        <Text style={styles.topTitle}>KB Admin Console</Text>
        <View style={{ width: 24 }} />
      </View>

      {loading ? (
        <View style={styles.center}>
          <ActivityIndicator size="large" color={Colors.primary} />
        </View>
      ) : (
        <ScrollView
          contentContainerStyle={styles.scroll}
          refreshControl={
            <RefreshControl
              refreshing={refreshing}
              onRefresh={() => {
                setRefreshing(true);
                loadAdminData();
              }}
              tintColor={Colors.primary}
            />
          }
        >
          {/* Stats Grid */}
          {stats && (
            <View style={styles.statsGrid}>
              <View style={styles.statCard}>
                <Text style={styles.statValue}>{stats.indexedDocuments}/{stats.totalDocuments}</Text>
                <Text style={styles.statLabel}>Indexed Docs</Text>
              </View>
              <View style={styles.statCard}>
                <Text style={[styles.statValue, { color: Colors.accent }]}>{stats.totalChunks}</Text>
                <Text style={styles.statLabel}>Vector Chunks</Text>
              </View>
              <View style={styles.statCard}>
                <Text style={styles.statValue}>{stats.totalUsers}</Text>
                <Text style={styles.statLabel}>Users</Text>
              </View>
              <View style={styles.statCard}>
                <Text style={styles.statValue}>{stats.totalConversations}</Text>
                <Text style={styles.statLabel}>Conversations</Text>
              </View>
            </View>
          )}

          {/* Latest Job Status */}
          {latestJob && (
            <View style={styles.jobCard}>
              <Text style={styles.jobHeader}>LATEST INGESTION JOB · {latestJob.status}</Text>
              <Text style={styles.jobMeta}>
                Processed: {latestJob.processedFiles} · Skipped: {latestJob.skippedFiles} · Failed: {latestJob.failedFiles} / {latestJob.totalFiles}
              </Text>
              {latestJob.summaryMessage ? (
                <Text style={styles.jobSummary}>{latestJob.summaryMessage}</Text>
              ) : null}
            </View>
          )}

          {/* Controls */}
          <View style={styles.controls}>
            <CyberButton
              title="Run Idempotent Corpus Ingestion"
              onPress={() => triggerIngest(false)}
              loading={ingesting}
            />
            <CyberButton
              title="Upload New Security Document"
              variant="secondary"
              onPress={handleUpload}
            />
            <CyberButton
              title="Force Full ChromaDB Reindex"
              variant="danger"
              onPress={() => triggerIngest(true)}
            />
          </View>

          {/* Documents List */}
          <Text style={styles.sectionTitle}>Indexed Knowledge Documents ({docs.length})</Text>
          {docs.map((d) => (
            <View key={d.id} style={styles.docRow}>
              <View style={styles.docInfo}>
                <Text style={styles.docCode}>
                  {d.documentCode} · {d.format} · {d.language.toUpperCase()}
                </Text>
                <Text style={styles.docTitle} numberOfLines={2}>
                  {d.title}
                </Text>
                <Text style={styles.docMeta}>
                  {d.organization} · {d.chunkCount} chunks · {d.status}
                </Text>
              </View>
              <TouchableOpacity onPress={() => confirmDeleteDoc(d)} style={styles.trashBtn}>
                <Ionicons name="trash-outline" size={18} color={Colors.danger} />
              </TouchableOpacity>
            </View>
          ))}
        </ScrollView>
      )}
    </SafeAreaView>
  );
};

const styles = StyleSheet.create({
  safe: { flex: 1, backgroundColor: Colors.background },
  topBar: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    padding: Spacing.md,
    borderBottomWidth: 1,
    borderBottomColor: Colors.surfaceBorder,
    backgroundColor: Colors.surface,
  },
  topTitle: { color: Colors.textPrimary, fontSize: 17, fontWeight: '800' },
  center: { flex: 1, justifyContent: 'center', alignItems: 'center' },
  scroll: { padding: Spacing.lg, paddingBottom: 40, gap: Spacing.md },
  deniedBox: { flex: 1, justifyContent: 'center', alignItems: 'center', padding: Spacing.xl, gap: 12 },
  deniedTitle: { color: Colors.textPrimary, fontSize: 19, fontWeight: '800' },
  deniedText: { color: Colors.textSecondary, textAlign: 'center', marginBottom: 10 },
  statsGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: 10, justifyContent: 'space-between' },
  statCard: {
    width: '48%',
    backgroundColor: Colors.surface,
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
    borderRadius: Radii.md,
    padding: 14,
  },
  statValue: { color: Colors.primary, fontSize: 22, fontWeight: '800' },
  statLabel: { color: Colors.textSecondary, fontSize: 12, marginTop: 4 },
  jobCard: {
    backgroundColor: Colors.surface,
    borderWidth: 1,
    borderColor: 'rgba(0, 212, 255, 0.35)',
    borderRadius: Radii.md,
    padding: 14,
  },
  jobHeader: { color: Colors.primary, fontSize: 11.5, fontWeight: '800', letterSpacing: 0.7 },
  jobMeta: { color: Colors.textPrimary, fontSize: 13, marginTop: 6, fontWeight: '600' },
  jobSummary: { color: Colors.textSecondary, fontSize: 12, marginTop: 4 },
  controls: { gap: 10 },
  sectionTitle: { color: Colors.textPrimary, fontSize: 16, fontWeight: '700', marginTop: 6 },
  docRow: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: Colors.surface,
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
    borderRadius: Radii.md,
    padding: 12,
    gap: 10,
  },
  docInfo: { flex: 1 },
  docCode: { color: Colors.accent, fontSize: 11, fontWeight: '800' },
  docTitle: { color: Colors.textPrimary, fontSize: 13.5, fontWeight: '700', marginTop: 2 },
  docMeta: { color: Colors.textSecondary, fontSize: 11.5, marginTop: 4 },
  trashBtn: { padding: 8, backgroundColor: Colors.dangerSoft, borderRadius: Radii.sm },
});
