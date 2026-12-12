import React from 'react';
import { View, Text, StyleSheet } from 'react-native';
import { Colors, Radii } from '../theme/colors';

interface Props {
  content: string;
  isUser?: boolean;
}

/**
 * Lightweight, zero-native-crash Markdown renderer tailored for cybersecurity RAG responses:
 * supports headings (### / ##), bullet lists, numbered lists, fenced code blocks, and **bold** spans.
 */
export const MarkdownText: React.FC<Props> = ({ content, isUser = false }) => {
  const lines = content.split('\n');
  const elements: React.ReactNode[] = [];
  let inCodeBlock = false;
  let codeLines: string[] = [];

  const renderInline = (text: string, keyPrefix: string) => {
    const parts = text.split(/(\*\*[^*]+\*\*|`[^`]+`)/g);
    return parts.map((part, idx) => {
      if (part.startsWith('**') && part.endsWith('**')) {
        return (
          <Text key={`${keyPrefix}-${idx}`} style={[styles.bold, isUser && styles.userText]}>
            {part.slice(2, -2)}
          </Text>
        );
      }
      if (part.startsWith('`') && part.endsWith('`')) {
        return (
          <Text key={`${keyPrefix}-${idx}`} style={styles.inlineCode}>
            {part.slice(1, -1)}
          </Text>
        );
      }
      return (
        <Text key={`${keyPrefix}-${idx}`} style={[styles.body, isUser && styles.userText]}>
          {part}
        </Text>
      );
    });
  };

  lines.forEach((rawLine, idx) => {
    const trimmed = rawLine.trim();
    if (trimmed.startsWith('```')) {
      if (inCodeBlock) {
        elements.push(
          <View key={`code-${idx}`} style={styles.codeBlock}>
            <Text style={styles.codeText}>{codeLines.join('\n')}</Text>
          </View>
        );
        codeLines = [];
        inCodeBlock = false;
      } else {
        inCodeBlock = true;
      }
      return;
    }

    if (inCodeBlock) {
      codeLines.push(rawLine);
      return;
    }

    if (!trimmed) {
      elements.push(<View key={`sp-${idx}`} style={styles.spacer} />);
      return;
    }

    if (trimmed.startsWith('### ') || trimmed.startsWith('## ') || trimmed.startsWith('# ')) {
      const headingText = trimmed.replace(/^#{1,3}\s+/, '');
      elements.push(
        <Text key={`h-${idx}`} style={[styles.heading, isUser && styles.userText]}>
          {headingText}
        </Text>
      );
      return;
    }

    if (trimmed.startsWith('- ') || trimmed.startsWith('* ')) {
      elements.push(
        <View key={`li-${idx}`} style={styles.bulletRow}>
          <Text style={styles.bulletDot}>•</Text>
          <Text style={styles.bulletContent}>{renderInline(trimmed.slice(2), `b-${idx}`)}</Text>
        </View>
      );
      return;
    }

    elements.push(
      <Text key={`p-${idx}`} style={styles.paragraph}>
        {renderInline(trimmed, `p-${idx}`)}
      </Text>
    );
  });

  if (inCodeBlock && codeLines.length > 0) {
    elements.push(
      <View key="code-end" style={styles.codeBlock}>
        <Text style={styles.codeText}>{codeLines.join('\n')}</Text>
      </View>
    );
  }

  return <View>{elements}</View>;
};

const styles = StyleSheet.create({
  paragraph: {
    lineHeight: 21,
    marginBottom: 4,
  },
  body: {
    color: Colors.textPrimary,
    fontSize: 14.5,
  },
  userText: {
    color: Colors.background,
  },
  bold: {
    fontWeight: '700',
    color: Colors.textPrimary,
    fontSize: 14.5,
  },
  heading: {
    color: Colors.primary,
    fontSize: 15.5,
    fontWeight: '700',
    marginTop: 6,
    marginBottom: 4,
  },
  bulletRow: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    marginBottom: 4,
    paddingLeft: 4,
  },
  bulletDot: {
    color: Colors.accent,
    fontWeight: '700',
    marginRight: 8,
    fontSize: 15,
    lineHeight: 21,
  },
  bulletContent: {
    flex: 1,
    lineHeight: 21,
  },
  inlineCode: {
    fontFamily: 'monospace',
    backgroundColor: 'rgba(0, 212, 255, 0.15)',
    color: Colors.primary,
    fontSize: 13,
  },
  codeBlock: {
    backgroundColor: '#050E1B',
    borderWidth: 1,
    borderColor: Colors.surfaceBorder,
    borderRadius: Radii.sm,
    padding: 10,
    marginVertical: 6,
  },
  codeText: {
    fontFamily: 'monospace',
    color: Colors.accent,
    fontSize: 12.5,
    lineHeight: 18,
  },
  spacer: {
    height: 6,
  },
});
