using System;
using System.IO;
using System.Threading;
using System.Windows.Forms;

namespace RajaswaMitra;

internal static class Program
{
    private const string SingleInstanceMutexName = @"Local\RajaswaMitra_Desktop_v11_SingleInstance";

    [STAThread]
    private static void Main()
    {
        using var mutex = new Mutex(true, SingleInstanceMutexName, out bool createdNew);
        if (!createdNew)
        {
            MessageBox.Show(
                "Rajaswa Mitra is already running on this computer.\n\nPlease check your Windows taskbar.",
                "Rajaswa Mitra",
                MessageBoxButtons.OK,
                MessageBoxIcon.Information
            );
            return;
        }

        Application.SetUnhandledExceptionMode(UnhandledExceptionMode.CatchException);
        Application.ThreadException += (_, args) =>
        {
            LogCrash("UIThread", args.Exception);
            MessageBox.Show(
                $"An unexpected error occurred:\n\n{args.Exception.Message}\n\nYour case diary data remains safely stored on this PC.",
                "Rajaswa Mitra — Error",
                MessageBoxButtons.OK,
                MessageBoxIcon.Error
            );
        };
        AppDomain.CurrentDomain.UnhandledException += (_, args) =>
        {
            var ex = args.ExceptionObject as Exception;
            LogCrash("AppDomain", ex);
            MessageBox.Show(
                $"A critical error occurred:\n\n{ex?.Message ?? "Unknown error"}",
                "Rajaswa Mitra — Critical Error",
                MessageBoxButtons.OK,
                MessageBoxIcon.Error
            );
        };

        ApplicationConfiguration.Initialize();

        // Future-ready payment & cryptographic licensing gate:
        // Currently LicenseManager.LicensingEnabled == false (100% Free Goodwill active).
        // When flipped to true in a future paid release, enforces ECDSA P-256 + DPAPI license.
        if (!LicenseManager.EnsureLicensedOrShowDialog())
        {
            return;
        }

        Application.Run(new MainForm());
    }

    private static void LogCrash(string source, Exception? ex)
    {
        try
        {
            string dir = Path.Combine(
                Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
                "RajaswaMitra"
            );
            Directory.CreateDirectory(dir);
            string logPath = Path.Combine(dir, "crash.log");
            string entry = $"[{DateTime.Now:yyyy-MM-dd HH:mm:ss}] [{source}] {ex}\n---\n";
            File.AppendAllText(logPath, entry);
        }
        catch { }
    }
}
