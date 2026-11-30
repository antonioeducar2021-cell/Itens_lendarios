
package br.com.itenslendarios;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ItemDespawnEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ItensLendarios extends JavaPlugin implements Listener {

    private NamespacedKey itemKey;

    private final Set<UUID> penaAtiva = new HashSet<>();
    private final Set<UUID> invisibilidadeDoPlugin = new HashSet<>();

    private final Map<UUID, Long> cooldownCorno = new HashMap<>();
    private final Map<UUID, Long> invisibilidadeSuspensaAte = new HashMap<>();

    private static final long TEMPO_CORNO = 5000L;

    @Override
    public void onEnable() {

        itemKey = new NamespacedKey(this, "item_lendario");

        getServer().getPluginManager().registerEvents(this, this);

        if (getCommand("itenslendarios") != null) {

            getCommand("itenslendarios").setExecutor((sender, command, label, args) -> {

                if (!sender.hasPermission("itenslendarios.admin")) {
                    sender.sendMessage("§cVocê não tem permissão.");
                    return true;
                }

                if (args.length < 1 || args.length > 2) {
                    sender.sendMessage("§eUso: /itenslendarios <tridente|corno|pena> [jogador]");
                    return true;
                }

                Player alvo;

                if (args.length == 2) {

                    alvo = Bukkit.getPlayerExact(args[1]);

                    if (alvo == null) {
                        sender.sendMessage("§cJogador não encontrado.");
                        return true;
                    }

                } else if (sender instanceof Player p) {

                    alvo = p;

                } else {

                    sender.sendMessage("§cInforme um jogador.");
                    return true;
                }

                ItemStack item = switch (args[0].toLowerCase()) {

                    case "tridente", "z" -> criarTridente();

                    case "corno", "x" -> criarItem(
                            Material.GOAT_HORN,
                            "§6Corno X",
                            "corno_x"
                    );

                    case "pena", "w" -> criarItem(
                            Material.FEATHER,
                            "§bPena W",
                            "pena_w"
                    );

                    default -> null;
                };

                if (item == null) {
                    sender.sendMessage("§cItem inválido. Use tridente, corno ou pena.");
                    return true;
                }

                alvo.getInventory().addItem(item).values().forEach(left ->
                        alvo.getWorld().dropItemNaturally(alvo.getLocation(), left));

                sender.sendMessage("§aItem entregue para " + alvo.getName() + ".");

                return true;
            });
        }

        Bukkit.getScheduler().runTaskTimer(
                this,
                this::atualizarPenas,
                1L,
                5L
        );

        getLogger().info("ITENS LENDARIOS - VERSAO DE TESTE 5 CARREGADA!");
    }

    @Override
    public void onDisable() {

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            for (Player target : Bukkit.getOnlinePlayers()) {

                if (!viewer.equals(target)) {
                    restaurarEquipamentos(viewer, target);
                }
            }
        }

        for (UUID uuid : invisibilidadeDoPlugin) {

            Player player = Bukkit.getPlayer(uuid);

            if (player != null) {
                player.removePotionEffect(PotionEffectType.INVISIBILITY);
            }
        }

        penaAtiva.clear();
        invisibilidadeDoPlugin.clear();
        invisibilidadeSuspensaAte.clear();
        cooldownCorno.clear();
    }

    // =====================================================
    // CRIAÇÃO DOS ITENS
    // =====================================================

    private ItemStack criarItem(Material material, String nome, String id) {

        ItemStack stack = new ItemStack(material);

        ItemMeta meta = stack.getItemMeta();

        meta.setDisplayName(nome);

        meta.getPersistentDataContainer().set(
                itemKey,
                PersistentDataType.STRING,
                id
        );

        stack.setItemMeta(meta);

        return stack;
    }

    private ItemStack criarTridente() {

        ItemStack stack = criarItem(
                Material.TRIDENT,
                "§cTridente Z",
                "tridente_z"
        );

        ItemMeta meta = stack.getItemMeta();

        meta.addEnchant(Enchantment.IMPALING, 6, true);
        meta.addEnchant(Enchantment.LOYALTY, 6, true);
        meta.addEnchant(Enchantment.CHANNELING, 1, true);
        meta.addEnchant(Enchantment.UNBREAKING, 255, true);
        meta.addEnchant(Enchantment.MENDING, 1, true);

        meta.setUnbreakable(true);

        stack.setItemMeta(meta);

        return stack;
    }

    private String id(ItemStack stack) {

        if (stack == null || !stack.hasItemMeta()) {
            return null;
        }

        return stack.getItemMeta()
                .getPersistentDataContainer()
                .get(itemKey, PersistentDataType.STRING);
    }

    private boolean eh(ItemStack stack, String wanted) {
        return wanted.equals(id(stack));
    }

    // =====================================================
    // PENA W
    // =====================================================

    private void atualizarPenas() {

        for (Player player : Bukkit.getOnlinePlayers()) {

            UUID uuid = player.getUniqueId();

            boolean ativa =
                    eh(player.getInventory().getItemInMainHand(), "pena_w")
                    || eh(player.getInventory().getItemInOffHand(), "pena_w");

            if (ativa) {

                penaAtiva.add(uuid);

                Long suspensaAte = invisibilidadeSuspensaAte.get(uuid);

                // Mantém o jogador visível durante o segundo de revelação.
                if (suspensaAte != null
                        && System.currentTimeMillis() < suspensaAte) {

                    if (invisibilidadeDoPlugin.remove(uuid)) {
                        player.removePotionEffect(PotionEffectType.INVISIBILITY);
                    }

                    for (Player viewer : Bukkit.getOnlinePlayers()) {

                        if (!viewer.equals(player)) {
                            restaurarEquipamentos(viewer, player);
                        }
                    }

                    continue;
                }

                // O tempo de revelação terminou.
                invisibilidadeSuspensaAte.remove(uuid);

                if (!player.hasPotionEffect(PotionEffectType.INVISIBILITY)) {

                    player.addPotionEffect(new PotionEffect(
                            PotionEffectType.INVISIBILITY,
                            30,
                            0,
                            false,
                            false,
                            false
                    ));

                    invisibilidadeDoPlugin.add(uuid);
                }

                // Oculta somente os equipamentos.
                for (Player viewer : Bukkit.getOnlinePlayers()) {

                    if (!viewer.equals(player)) {
                        esconderEquipamentos(viewer, player);
                    }
                }

            } else if (penaAtiva.remove(uuid)) {

                invisibilidadeSuspensaAte.remove(uuid);

                if (invisibilidadeDoPlugin.remove(uuid)) {
                    player.removePotionEffect(PotionEffectType.INVISIBILITY);
                }

                for (Player viewer : Bukkit.getOnlinePlayers()) {

                    if (!viewer.equals(player)) {
                        restaurarEquipamentos(viewer, player);
                    }
                }
            }
        }
    }

    private void esconderEquipamentos(Player viewer, Player target) {

        ItemStack vazio = new ItemStack(Material.AIR);

        viewer.sendEquipmentChange(target, EquipmentSlot.HAND, vazio);
        viewer.sendEquipmentChange(target, EquipmentSlot.OFF_HAND, vazio);
        viewer.sendEquipmentChange(target, EquipmentSlot.HEAD, vazio);
        viewer.sendEquipmentChange(target, EquipmentSlot.CHEST, vazio);
        viewer.sendEquipmentChange(target, EquipmentSlot.LEGS, vazio);
        viewer.sendEquipmentChange(target, EquipmentSlot.FEET, vazio);
    }

    private void restaurarEquipamentos(Player viewer, Player target) {

        viewer.sendEquipmentChange(
                target,
                EquipmentSlot.HAND,
                target.getInventory().getItemInMainHand()
        );

        viewer.sendEquipmentChange(
                target,
                EquipmentSlot.OFF_HAND,
                target.getInventory().getItemInOffHand()
        );

        viewer.sendEquipmentChange(
                target,
                EquipmentSlot.HEAD,
                target.getInventory().getHelmet()
        );

        viewer.sendEquipmentChange(
                target,
                EquipmentSlot.CHEST,
                target.getInventory().getChestplate()
        );

        viewer.sendEquipmentChange(
                target,
                EquipmentSlot.LEGS,
                target.getInventory().getLeggings()
        );

        viewer.sendEquipmentChange(
                target,
                EquipmentSlot.FEET,
                target.getInventory().getBoots()
        );
    }

    // Revela o jogador por um segundo quando ele recebe dano.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void aoReceberDano(EntityDamageEvent event) {

        if (!(event.getEntity() instanceof Player player)) return;

        UUID uuid = player.getUniqueId();

        if (!penaAtiva.contains(uuid)) return;

        invisibilidadeSuspensaAte.put(
                uuid,
                System.currentTimeMillis() + 1000L
        );

        if (invisibilidadeDoPlugin.remove(uuid)) {
            player.removePotionEffect(PotionEffectType.INVISIBILITY);
        }

        for (Player viewer : Bukkit.getOnlinePlayers()) {

            if (!viewer.equals(player)) {
                restaurarEquipamentos(viewer, player);
            }
        }
    }

    // =====================================================
    // TRIDENTE Z
    // =====================================================

    @EventHandler
    public void aoArremessar(ProjectileLaunchEvent event) {

        if (!(event.getEntity() instanceof Trident trident)) return;

        if (!(trident.getShooter() instanceof Player player)) return;

        ItemStack mao = player.getInventory().getItemInMainHand();

        if (!eh(mao, "tridente_z")) {
            mao = player.getInventory().getItemInOffHand();
        }

        if (!eh(mao, "tridente_z")) return;

        trident.getPersistentDataContainer().set(
                itemKey,
                PersistentDataType.STRING,
                "tridente_z"
        );

        trident.setPierceLevel(6);
        trident.setLoyaltyLevel(6);
    }

    @EventHandler
    public void danoDoTridente(EntityDamageByEntityEvent event) {

        if (!(event.getDamager() instanceof Trident trident)) return;

        if (!"tridente_z".equals(
                trident.getPersistentDataContainer()
                        .get(itemKey, PersistentDataType.STRING))) {
            return;
        }

        if (event.getEntity() instanceof Player target) {

            target.addPotionEffect(new PotionEffect(
                    PotionEffectType.BLINDNESS,
                    100,
                    0,
                    false,
                    false,
                    true
            ));

            target.addPotionEffect(new PotionEffect(
                    PotionEffectType.SLOWNESS,
                    100,
                    4,
                    false,
                    false,
                    true
            ));
        }
    }

    @EventHandler
    public void protegerDurabilidade(PlayerItemDamageEvent event) {

        if (eh(event.getItem(), "tridente_z")) {
            event.setCancelled(true);
        }
    }

    // =====================================================
    // CORNO X
    // =====================================================

    @EventHandler
    public void aoUsarCorno(PlayerInteractEvent event) {

        if (event.getHand() != EquipmentSlot.HAND) return;

        ItemStack hand = event.getItem();

        if (!eh(hand, "corno_x")) return;

        event.setCancelled(true);

        Player user = event.getPlayer();

        UUID uuid = user.getUniqueId();

        long agora = System.currentTimeMillis();

        // Verifica o cooldown antes de executar o efeito.
        Long liberadoEm = cooldownCorno.get(uuid);

        if (liberadoEm != null && agora < liberadoEm) {

            long restante = liberadoEm - agora;

            int ticksRestantes = (int) Math.ceil(restante / 50.0);

            user.setCooldown(Material.GOAT_HORN, ticksRestantes);

            return;
        }

        // Inicia o cooldown de cinco segundos.
        cooldownCorno.put(uuid, agora + TEMPO_CORNO);

        user.setCooldown(Material.GOAT_HORN, 100);

        Vector direction = user.getLocation().getDirection().normalize();

        for (Entity entity : user.getNearbyEntities(15, 15, 15)) {

            if (!(entity instanceof LivingEntity target)) continue;

            if (target.equals(user)) continue;

            Vector away = target.getLocation().toVector()
                    .subtract(user.getLocation().toVector());

            if (away.lengthSquared() <= 225) {

                Vector push = away.lengthSquared() == 0
                        ? direction.clone()
                        : away.normalize();

                target.setVelocity(
                        push.multiply(2.0).setY(0.65)
                );
            }
        }

        user.getWorld().playSound(
                user.getLocation(),
                Sound.ITEM_GOAT_HORN_SOUND_0,
                1.5f,
                0.8f
        );

        user.getWorld().spawnParticle(
                Particle.GUST,
                user.getLocation().add(0, 1, 0),
                30,
                2,
                1,
                2,
                0.15
        );
    }

    // =====================================================
    // PROTEÇÃO DOS ITENS LENDÁRIOS
    // =====================================================

    @EventHandler
    public void protegerItemNoChao(EntityDamageEvent event) {

        if (!(event.getEntity() instanceof org.bukkit.entity.Item item)) return;

        if (eh(item.getItemStack(), "tridente_z")
                || eh(item.getItemStack(), "corno_x")
                || eh(item.getItemStack(), "pena_w")) {

            if (event.getCause() != EntityDamageEvent.DamageCause.VOID) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void impedirDesaparecimento(ItemDespawnEvent event) {

        ItemStack stack = event.getEntity().getItemStack();

        if (eh(stack, "tridente_z")
                || eh(stack, "corno_x")
                || eh(stack, "pena_w")) {

            event.setCancelled(true);
        }
    }

    // =====================================================
    // ATUALIZAÇÕES DA PENA
    // =====================================================

    @EventHandler
    public void aoTrocarMao(PlayerSwapHandItemsEvent event) {
        Bukkit.getScheduler().runTask(this, this::atualizarPenas);
    }

    @EventHandler
    public void aoMudarSlot(PlayerItemHeldEvent event) {
        Bukkit.getScheduler().runTask(this, this::atualizarPenas);
    }

    @EventHandler
    public void aoEntrar(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTaskLater(this, this::atualizarPenas, 2L);
    }

    @EventHandler
    public void aoMudarMundo(PlayerChangedWorldEvent event) {
        Bukkit.getScheduler().runTaskLater(this, this::atualizarPenas, 2L);
    }

    @EventHandler
    public void aoSair(PlayerQuitEvent event) {

        UUID uuid = event.getPlayer().getUniqueId();

        penaAtiva.remove(uuid);
        invisibilidadeDoPlugin.remove(uuid);
        invisibilidadeSuspensaAte.remove(uuid);
        cooldownCorno.remove(uuid);
    }
}
