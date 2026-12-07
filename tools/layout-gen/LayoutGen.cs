// Gera telemetry-layout.json com o offset de cada campo da Ets2TelemetryStructure,
// calculado pelo proprio marshaller do .NET (Marshal.OffsetOf). O servidor Java usa
// esse arquivo para ler a memoria compartilhada exatamente como o servidor C# original.
//
// Uso: gerar.bat  (grava ..\..\src\main\resources\telemetry-layout.json)

using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Reflection;
using System.Runtime.InteropServices;
using System.Text;
using Funbit.Ets.Telemetry.Server.Data.Reader;

class LayoutGen
{
    static void Main(string[] args)
    {
        string outPath = args.Length > 0 ? args[0] : "telemetry-layout.json";
        Type t = typeof(Ets2TelemetryStructure);
        var fields = t.GetFields(BindingFlags.Public | BindingFlags.NonPublic | BindingFlags.Instance)
            .Select(f => new
            {
                f.Name,
                Offset = Marshal.OffsetOf(t, f.Name).ToInt32(),
                Type = f.FieldType,
                Count = CountOf(f)
            })
            .OrderBy(f => f.Offset)
            .ToList();

        var sb = new StringBuilder();
        sb.Append("{\n  \"size\": ").Append(Marshal.SizeOf(t)).Append(",\n  \"fields\": [\n");
        for (int i = 0; i < fields.Count; i++)
        {
            var f = fields[i];
            Type el = f.Type.IsArray ? f.Type.GetElementType() : f.Type;
            sb.Append("    {\"name\": \"").Append(f.Name)
              .Append("\", \"offset\": ").Append(f.Offset)
              .Append(", \"type\": \"").Append(TypeName(el))
              .Append("\", \"count\": ").Append(f.Count).Append("}")
              .Append(i < fields.Count - 1 ? ",\n" : "\n");
        }
        sb.Append("  ]\n}\n");
        File.WriteAllText(outPath, sb.ToString(), new UTF8Encoding(false));
        Console.WriteLine("Gerado " + outPath + " (" + fields.Count + " campos, " + Marshal.SizeOf(t) + " bytes)");
    }

    static int CountOf(FieldInfo f)
    {
        var m = f.GetCustomAttributes(typeof(MarshalAsAttribute), false).Cast<MarshalAsAttribute>().FirstOrDefault();
        return m != null && f.FieldType.IsArray ? m.SizeConst : 1;
    }

    static string TypeName(Type t)
    {
        if (t == typeof(byte)) return "u8";
        if (t == typeof(int)) return "i32";
        if (t == typeof(uint)) return "u32";
        if (t == typeof(long)) return "i64";
        if (t == typeof(ulong)) return "u64";
        if (t == typeof(float)) return "f32";
        if (t == typeof(double)) return "f64";
        throw new Exception("tipo nao suportado: " + t);
    }
}
