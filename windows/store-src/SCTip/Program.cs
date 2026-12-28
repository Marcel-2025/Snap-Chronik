// Snap Chronik – Danke-Geschenke (Microsoft-Store-Add-ons tip_small/tip_medium/tip_large, vom Entwickler verwaltete Verbrauchsgüter).
//   SCTip.exe tips <hwnd>          -> {"ok":true,"products":[{"token","storeId","price","title"}]}
//   SCTip.exe tip <token> <hwnd>   -> {"ok":true,"status":"Succeeded","fulfilled":"Succeeded"}
//   SCTip.exe review <hwnd>        -> offizielles Bewertungsfenster des Microsoft Store (RequestRateAndReviewAppAsync)
// Nach dem Kauf wird das Verbrauchsgut sofort eingelöst (ReportConsumableFulfillmentAsync), damit es erneut kaufbar ist.
using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading.Tasks;
using System.Text.Json;
using Windows.Services.Store;

static class P
{
    static readonly string[] Tokens = { "tip_small", "tip_medium", "tip_large" };
    static void Out(object o) => Console.WriteLine(JsonSerializer.Serialize(o));

    static StoreContext Ctx(string[] a, int i)
    {
        var c = StoreContext.GetDefault();
        if (a.Length > i && long.TryParse(a[i], out var h) && h != 0) WinRT.Interop.InitializeWithWindow.Initialize(c, new IntPtr(h));
        return c;
    }

    static async Task<List<StoreProduct>> Tips(StoreContext c)
    {
        var r = await c.GetAssociatedStoreProductsAsync(new[] { "Consumable", "UnmanagedConsumable" });
        if (r.ExtendedError != null) throw new Exception(r.ExtendedError.Message);
        return r.Products.Values.Where(p => Tokens.Contains(p.InAppOfferToken)).ToList();
    }

    static async Task<int> Main(string[] a)
    {
        try
        {
            if (a.Length >= 1 && a[0] == "tips")
            {
                var l = await Tips(Ctx(a, 1));
                Out(new { ok = true, products = l.Select(p => new { token = p.InAppOfferToken, storeId = p.StoreId, price = p.Price.FormattedPrice, title = p.Title }) });
                return 0;
            }
            if (a.Length >= 2 && a[0] == "tip")
            {
                var c = Ctx(a, 2);
                var p = (await Tips(c)).FirstOrDefault(x => x.InAppOfferToken == a[1]);
                if (p == null) { Out(new { ok = false, status = "NotFound" }); return 1; }
                var r = await c.RequestPurchaseAsync(p.StoreId);
                var f = "";
                if (r.Status == StorePurchaseStatus.Succeeded || r.Status == StorePurchaseStatus.AlreadyPurchased)
                    f = (await c.ReportConsumableFulfillmentAsync(p.StoreId, 1, Guid.NewGuid())).Status.ToString();
                Out(new { ok = r.Status == StorePurchaseStatus.Succeeded, status = r.Status.ToString(), fulfilled = f });
                return 0;
            }
            if (a.Length >= 1 && a[0] == "review")
            {
                var r = await Ctx(a, 1).RequestRateAndReviewAppAsync();
                Out(new { ok = r.Status == StoreRateAndReviewStatus.Succeeded, status = r.Status.ToString() });
                return 0;
            }
            Out(new { ok = false, error = "Aufruf: tips <hwnd> | tip <token> <hwnd> | review <hwnd>" });
            return 2;
        }
        catch (Exception e) { Out(new { ok = false, error = e.Message }); return 1; }
    }
}
