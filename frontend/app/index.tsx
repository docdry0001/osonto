import React, { useState, useMemo } from "react";
import {
  View,
  Text,
  StyleSheet,
  TextInput,
  TouchableOpacity,
  ActivityIndicator,
  ScrollView,
  KeyboardAvoidingView,
  Platform,
  Linking,
} from "react-native";
import { SafeAreaView } from "react-native-safe-area-context";
import { StatusBar } from "expo-status-bar";

const BACKEND_URL = process.env.EXPO_PUBLIC_BACKEND_URL;

type Profile = { platform: string; url: string; username: string; confidence?: string };
type Mention = { text: string; source: string; url: string; confidence?: string };
type Correlated = { fact: string; evidence: string; confidence?: string };
type Report = {
  executive_summary?: string;
  possible_profiles?: Profile[];
  public_mentions?: Mention[];
  correlated_data?: Correlated[];
  confidence_level?: string;
  sources?: string[];
};
type Scan = {
  id: string;
  target: string;
  kind: string;
  plan?: string[];
  report?: Report;
};

const COLORS = {
  bg: "#0B0F14",
  surface: "#111820",
  surfaceAlt: "#19222C",
  text: "#E6F0F5",
  muted: "#8FA1AD",
  accent: "#3DDC84",
  warn: "#FFC857",
  danger: "#FF5C5C",
};

function confStyle(c?: string) {
  const k = (c || "unverified").toLowerCase();
  if (k.startsWith("verified")) return { bg: "#1F3B2C", fg: COLORS.accent, label: "VERIFIED" };
  if (k.startsWith("likely")) return { bg: "#3B331B", fg: COLORS.warn, label: "LIKELY" };
  return { bg: "#2A2F36", fg: COLORS.muted, label: "UNVERIFIED" };
}

function ConfChip({ value }: { value?: string }) {
  const s = confStyle(value);
  return (
    <View style={[styles.chip, { backgroundColor: s.bg }]} testID={`conf-${s.label.toLowerCase()}`}>
      <Text style={[styles.chipText, { color: s.fg }]}>{s.label}</Text>
    </View>
  );
}

export default function Index() {
  const [target, setTarget] = useState("");
  const [loading, setLoading] = useState(false);
  const [scan, setScan] = useState<Scan | null>(null);
  const [error, setError] = useState<string | null>(null);

  const canRun = useMemo(() => target.trim().length > 0 && !loading, [target, loading]);

  async function runScan() {
    if (!BACKEND_URL) {
      setError("EXPO_PUBLIC_BACKEND_URL is not set");
      return;
    }
    setError(null);
    setScan(null);
    setLoading(true);
    try {
      const r = await fetch(`${BACKEND_URL}/api/osint/scan`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ target: target.trim() }),
      });
      if (!r.ok) throw new Error(`HTTP ${r.status}`);
      const data: Scan = await r.json();
      setScan(data);
    } catch (e: any) {
      setError(e?.message || "Request failed");
    } finally {
      setLoading(false);
    }
  }

  return (
    <SafeAreaView style={styles.root} edges={["top", "left", "right"]}>
      <StatusBar style="light" />
      <KeyboardAvoidingView
        style={styles.flex}
        behavior={Platform.OS === "ios" ? "padding" : "height"}
      >
        <ScrollView contentContainerStyle={styles.scroll} keyboardShouldPersistTaps="handled">
          <View style={styles.header}>
            <Text style={styles.title} testID="app-title">Stryker Modern</Text>
            <Text style={styles.subtitle}>Cybersecurity toolbox · AI OSINT assistant</Text>
          </View>

          <View style={styles.card}>
            <Text style={styles.label}>OSINT Agent · Claude Sonnet 4.5</Text>
            <TextInput
              value={target}
              onChangeText={setTarget}
              placeholder="username / email / domain / name"
              placeholderTextColor={COLORS.muted}
              autoCapitalize="none"
              autoCorrect={false}
              editable={!loading}
              returnKeyType="search"
              onSubmitEditing={runScan}
              style={styles.input}
              testID="osint-target-input"
            />
            <View style={styles.row}>
              <TouchableOpacity
                onPress={runScan}
                disabled={!canRun}
                style={[styles.btnPrimary, !canRun && styles.btnDisabled]}
                testID="osint-run-btn"
              >
                {loading ? (
                  <View style={styles.row}>
                    <ActivityIndicator color="#000" />
                    <Text style={styles.btnPrimaryText}>  Running…</Text>
                  </View>
                ) : (
                  <Text style={styles.btnPrimaryText}>Run OSINT scan</Text>
                )}
              </TouchableOpacity>
              <TouchableOpacity
                onPress={() => { setTarget(""); setScan(null); setError(null); }}
                disabled={loading}
                style={styles.btnGhost}
                testID="osint-clear-btn"
              >
                <Text style={styles.btnGhostText}>Clear</Text>
              </TouchableOpacity>
            </View>
            {error && <Text style={styles.error} testID="osint-error">{error}</Text>}
          </View>

          {scan && (
            <View testID="osint-report">
              <Section title={`Report — ${scan.target}`} sub={`kind: ${scan.kind}`}>
                {scan.plan && scan.plan.length > 0 && (
                  <>
                    <Text style={styles.sectionLabel}>Search plan</Text>
                    {scan.plan.map((q, i) => (
                      <Text key={i} style={styles.mono}>• {q}</Text>
                    ))}
                  </>
                )}
              </Section>

              <Section title="Executive Summary">
                <Text style={styles.body}>
                  {scan.report?.executive_summary || "No summary produced."}
                </Text>
              </Section>

              <Section title="Possible Profiles">
                {(scan.report?.possible_profiles || []).length === 0 ? (
                  <Text style={styles.muted}>None identified.</Text>
                ) : (
                  scan.report!.possible_profiles!.map((p, i) => (
                    <TouchableOpacity
                      key={i}
                      style={styles.item}
                      onPress={() => p.url && Linking.openURL(p.url)}
                    >
                      <View style={styles.flex}>
                        <Text style={styles.itemTitle}>{p.platform} — {p.username}</Text>
                        <Text style={styles.muted}>{p.url}</Text>
                      </View>
                      <ConfChip value={p.confidence} />
                    </TouchableOpacity>
                  ))
                )}
              </Section>

              <Section title="Public Mentions">
                {(scan.report?.public_mentions || []).length === 0 ? (
                  <Text style={styles.muted}>None identified.</Text>
                ) : (
                  scan.report!.public_mentions!.map((m, i) => (
                    <View key={i} style={styles.itemCol}>
                      <View style={styles.row}>
                        <Text style={[styles.sectionLabel, styles.flex]}>{m.source || "source"}</Text>
                        {m.confidence && <ConfChip value={m.confidence} />}
                      </View>
                      <Text style={styles.body}>{m.text}</Text>
                      {m.url ? <Text style={styles.muted}>{m.url}</Text> : null}
                    </View>
                  ))
                )}
              </Section>

              <Section title="Correlated Data">
                {(scan.report?.correlated_data || []).length === 0 ? (
                  <Text style={styles.muted}>None.</Text>
                ) : (
                  scan.report!.correlated_data!.map((c, i) => (
                    <View key={i} style={styles.item}>
                      <View style={styles.flex}>
                        <Text style={styles.body}>{c.fact}</Text>
                        {c.evidence ? <Text style={styles.muted}>evidence: {c.evidence}</Text> : null}
                      </View>
                      <ConfChip value={c.confidence} />
                    </View>
                  ))
                )}
              </Section>

              <Section title="Confidence Level">
                <Text style={styles.body}>{scan.report?.confidence_level || "unspecified"}</Text>
              </Section>

              <Section title="Sources">
                {(scan.report?.sources || []).length === 0 ? (
                  <Text style={styles.muted}>No sources recorded.</Text>
                ) : (
                  scan.report!.sources!.map((s, i) => (
                    <TouchableOpacity key={i} onPress={() => Linking.openURL(s)}>
                      <Text style={styles.link}>• {s}</Text>
                    </TouchableOpacity>
                  ))
                )}
              </Section>
            </View>
          )}

          <View style={styles.footer}>
            <Text style={styles.muted}>
              Android native project: /app/android-project (Kotlin + Compose).
              This Expo view is a demo client for the same backend.
            </Text>
          </View>
        </ScrollView>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}

function Section({ title, sub, children }: { title: string; sub?: string; children: React.ReactNode }) {
  return (
    <View style={styles.card}>
      <Text style={styles.cardTitle}>{title}</Text>
      {sub ? <Text style={styles.muted}>{sub}</Text> : null}
      <View style={{ height: 8 }} />
      {children}
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: COLORS.bg },
  flex: { flex: 1 },
  scroll: { padding: 16, paddingBottom: 48 },
  header: { marginBottom: 14 },
  title: { color: COLORS.text, fontSize: 22, fontWeight: "700" },
  subtitle: { color: COLORS.muted, fontSize: 13, marginTop: 2 },
  card: {
    backgroundColor: COLORS.surface,
    borderRadius: 12,
    padding: 14,
    marginBottom: 12,
  },
  cardTitle: { color: COLORS.text, fontSize: 15, fontWeight: "600", marginBottom: 4 },
  label: { color: COLORS.muted, fontSize: 11, fontWeight: "600", marginBottom: 8, textTransform: "uppercase", letterSpacing: 0.6 },
  sectionLabel: { color: COLORS.muted, fontSize: 11, fontWeight: "600" },
  input: {
    backgroundColor: COLORS.surfaceAlt,
    borderRadius: 10,
    paddingHorizontal: 12,
    paddingVertical: 12,
    color: COLORS.text,
    fontSize: 15,
    minHeight: 46,
  },
  row: { flexDirection: "row", alignItems: "center", gap: 8, marginTop: 10 },
  btnPrimary: {
    flex: 1,
    backgroundColor: COLORS.accent,
    borderRadius: 10,
    paddingVertical: 12,
    alignItems: "center",
    justifyContent: "center",
    minHeight: 46,
  },
  btnPrimaryText: { color: "#000", fontWeight: "700" },
  btnDisabled: { opacity: 0.5 },
  btnGhost: {
    borderColor: COLORS.surfaceAlt,
    borderWidth: 1,
    borderRadius: 10,
    paddingVertical: 12,
    paddingHorizontal: 14,
    minHeight: 46,
    justifyContent: "center",
  },
  btnGhostText: { color: COLORS.text, fontWeight: "600" },
  error: { color: COLORS.danger, marginTop: 8, fontSize: 12 },
  body: { color: COLORS.text, fontSize: 13, lineHeight: 19 },
  muted: { color: COLORS.muted, fontSize: 11, marginTop: 2 },
  mono: { color: "#C9D4DC", fontSize: 12, fontFamily: Platform.select({ ios: "Menlo", android: "monospace" }) },
  link: { color: "#8FC7FF", fontSize: 12, fontFamily: Platform.select({ ios: "Menlo", android: "monospace" }), paddingVertical: 3 },
  item: {
    flexDirection: "row",
    alignItems: "center",
    paddingVertical: 8,
    borderBottomColor: "#1B242E",
    borderBottomWidth: StyleSheet.hairlineWidth,
    gap: 8,
  },
  itemCol: {
    paddingVertical: 8,
    borderBottomColor: "#1B242E",
    borderBottomWidth: StyleSheet.hairlineWidth,
  },
  itemTitle: { color: COLORS.text, fontSize: 13, fontWeight: "500" },
  chip: { paddingHorizontal: 8, paddingVertical: 3, borderRadius: 6 },
  chipText: { fontSize: 10, fontWeight: "700", letterSpacing: 0.6 },
  footer: { marginTop: 12 },
});
