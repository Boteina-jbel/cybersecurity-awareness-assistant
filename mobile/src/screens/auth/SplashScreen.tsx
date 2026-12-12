import React, { useEffect, useRef } from 'react';
import { View, Text, StyleSheet, Animated } from 'react-native';
import { Colors } from '../../theme/colors';
import { CyberShieldLogo } from '../../components/CyberShieldLogo';

export const SplashScreen: React.FC = () => {
  const pulse = useRef(new Animated.Value(0.65)).current;

  useEffect(() => {
    const anim = Animated.loop(
      Animated.sequence([
        Animated.timing(pulse, { toValue: 1, duration: 900, useNativeDriver: true }),
        Animated.timing(pulse, { toValue: 0.65, duration: 900, useNativeDriver: true }),
      ])
    );
    anim.start();
    return () => anim.stop();
  }, [pulse]);

  return (
    <View style={styles.container}>
      <Animated.View style={{ opacity: pulse }}>
        <CyberShieldLogo size={88} />
      </Animated.View>
      <Text style={styles.title}>CyberGuard AI</Text>
      <Text style={styles.subtitle}>RAG-Powered Cybersecurity Knowledge Assistant</Text>
      <Text style={styles.status}>VERIFYING SECURE SESSION...</Text>
    </View>
  );
};

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: Colors.background,
    alignItems: 'center',
    justifyContent: 'center',
    padding: 24,
  },
  title: {
    color: Colors.textPrimary,
    fontSize: 28,
    fontWeight: '800',
    marginTop: 22,
    letterSpacing: 0.6,
  },
  subtitle: {
    color: Colors.textSecondary,
    fontSize: 14,
    marginTop: 8,
    textAlign: 'center',
  },
  status: {
    color: Colors.accent,
    fontSize: 11,
    fontWeight: '700',
    letterSpacing: 1.6,
    marginTop: 32,
  },
});
