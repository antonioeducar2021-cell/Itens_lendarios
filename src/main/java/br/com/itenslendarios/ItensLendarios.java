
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
import org.bukkit.entity.WitherSkull;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.ItemDespawnEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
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
    private final Map<UUID, Long> cooldownBaiacu = new HashMap<>();
    private final Map<UUID, Long> invisibilidadeSuspensaAte = new HashMap<>();

    private static final long TEMPO_CORNO = 5000L;
    private static final long TEMPO_BAIACU = 60000L;

    private static final String TRIDENTE = "tridente_z";
    private static final String CORNO = "corno_x";
    private static final String PENA = "pena_w";
    private static final String ARCO = "arco_s";
    private static final String BAIACU = "baiacu_t";
    private static final String CAPACETE = "capacete_u";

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
                    sender.sendMessage("§eUso: /itenslendarios <tridente|corno|pena|arco|baiacu|capacete> [jogador]");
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

                    case "corno", "x" ->
                            criarItem(Material.GOAT_HORN, "§aCorno X", CORNO);

                    case "pena", "w" ->
                            criarItem(Material.FEATHER, "§cPena W", PENA);

                    case "arco", "s" -> criarArco();

                    case "baiacu", "t" ->
                            criarItem(Material.PUFFERFISH, "§6Baiacu T", BAIACU);

                    case "capacete", "u" -> criarCapacete();

                    default -> null;
                };

                if (item == null) {
                    sender.sendMessage("§cItem inválido.");
                    return true;
                }

                alvo.getInventory().addItem(item).values().forEach(left ->
                        alvo.getWorld().dropItemNaturally(alvo.getLocation(), left));

                sender.sendMessage("§aArtefato entregue para " + alvo.getName() + ".");
                return true;
            });
        }

        Bukkit.getScheduler().runTaskTimer(this, this::atualizarPenas, 1L, 5L);

        getLogger().info("ARTEFATOS - PLUGIN CARREGADO!");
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
        cooldownBaiacu.clear();
    }

    // =====================================================
    // CRIAÇÃO DOS ARTEFATOS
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
                "§6Tridente Z",
                TRIDENTE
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

    private ItemStack criarArco() {

        ItemStack stack = criarItem(
                Material.BOW,
                "§0Arco S",
                ARCO
        );

        ItemMeta meta = stack.getItemMeta();

        meta.addEnchant(Enchantment.POWER, 5, true);
        meta.addEnchant(Enchantment.UNBREAKING, 255, true);
        meta.addEnchant(Enchantment.FLAME, 1, true);
        meta.addEnchant(Enchantment.PUNCH, 2, true);

        meta.setUnbreakable(true);

        stack.setItemMeta(meta);
        return stack;
    }

    private ItemStack criarCapacete() {

        ItemStack stack = criarItem(
                Material.CHAINMAIL_HELMET,
                "§9Capacete U",
                CAPACETE
        );

        ItemMeta meta = stack.getItemMeta();

        meta.addEnchant(Enchantment.PROTECTION, 10, true);
        meta.addEnchant(Enchantment.FIRE_PROTECTION, 10, true);
        meta.addEnchant(Enchantment.BLAST_PROTECTION, 10, true);
        meta.addEnchant(Enchantment.PROJECTILE_PROTECTION, 10, true);

        meta.addEnchant(Enchantment.UNBREAKING, 255, true);
        meta.addEnchant(Enchantment.AQUA_AFFINITY, 1, true);
        meta.addEnchant(Enchantment.RESPIRATION, 3, true);
        meta.addEnchant(Enchantment.THORNS, 5, true);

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

    private boolean ehArtefatoProtegido(ItemStack stack) {

        String itemId = id(stack);

        return TRIDENTE.equals(itemId)
                || CORNO.equals(itemId)
                || PENA.equals(itemId)
                || ARCO.equals(itemId)
                || BAIACU.equals(itemId)
                || CAPACETE.equals(itemId);
    }

    // =====================================================
    // PENA W
    // =====================================================

    private void atualizarPenas() {

        for (Player player : Bukkit.getOnlinePlayers()) {

            UUID uuid = player.getUniqueId();

            boolean ativa =
                    eh(player.getInventory().getItemInMainHand(), PENA)
                    || eh(player.getInventory().getItemInOffHand(), PENA);

            if (ativa) {

                penaAtiva.add(uuid);

                Long suspensaAte = invisibilidadeSuspensaAte.get(uuid);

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

        viewer.sendEquipmentChange(target, EquipmentSlot.HAND,
                target.getInventory().getItemInMainHand());

        viewer.sendEquipmentChange(target, EquipmentSlot.OFF_HAND,
                target.getInventory().getItemInOffHand());

        viewer.sendEquipmentChange(target, EquipmentSlot.HEAD,
                target.getInventory().getHelmet());

        viewer.sendEquipmentChange(target, EquipmentSlot.CHEST,
                target.getInventory().getChestplate());

        viewer.sendEquipmentChange(target, EquipmentSlot.LEGS,
                target.getInventory().getLeggings());

        viewer.sendEquipmentChange(target, EquipmentSlot.FEET,
                target.getInventory().getBoots());
    }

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

        if (!eh(mao, TRIDENTE)) {
            mao = player.getInventory().getItemInOffHand();
        }

        if (!eh(mao, TRIDENTE)) return;

        trident.getPersistentDataContainer().set(
                itemKey,
                PersistentDataType.STRING,
                TRIDENTE
        );

        trident.setPierceLevel(6);
        trident.setLoyaltyLevel(6);
    }

    @EventHandler
    public void danoDoTridente(EntityDamageByEntityEvent event) {

        if (!(event.getDamager() instanceof Trident trident)) return;

        if (!TRIDENTE.equals(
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

    // =====================================================
    // CORNO X
    // =====================================================

    @EventHandler
    public void aoUsarCorno(PlayerInteractEvent event) {

        if (event.getHand() != EquipmentSlot.HAND) return;

        if (event.getAction() != Action.RIGHT_CLICK_AIR
                && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        if (!eh(event.getItem(), CORNO)) return;

        event.setCancelled(true);

        Player user = event.getPlayer();
        UUID uuid = user.getUniqueId();
        long agora = System.currentTimeMillis();

        Long liberadoEm = cooldownCorno.get(uuid);

        if (liberadoEm != null && agora < liberadoEm) {

            int ticksRestantes = (int) Math.ceil(
                    (liberadoEm - agora) / 50.0
            );

            user.setCooldown(Material.GOAT_HORN, ticksRestantes);
            return;
        }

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
    // ARCO S - CABEÇAS DE WITHER
    // =====================================================

    @EventHandler(priority = EventPriority.HIGHEST)
    public void aoUsarArco(PlayerInteractEvent event) {

        if (event.getHand() != EquipmentSlot.HAND) return;

        if (event.getAction() != Action.RIGHT_CLICK_AIR
                && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        if (!eh(event.getItem(), ARCO)) return;

        // Impede o uso normal do arco.
        event.setCancelled(true);

        Player player = event.getPlayer();

        Vector direcao = player.getEyeLocation().getDirection().normalize();

        org.bukkit.Location origem = player.getEyeLocation()
                .add(direcao.clone().multiply(0.8));

        WitherSkull skull = player.getWorld().spawn(
                origem,
                WitherSkull.class
        );

        skull.setShooter(player);
        skull.setVelocity(direcao.multiply(1.5));
        skull.setYield(0.0f);
        skull.setIsIncendiary(false);

        skull.getPersistentDataContainer().set(
                itemKey,
                PersistentDataType.STRING,
                ARCO
        );

        player.getWorld().playSound(
                player.getLocation(),
                Sound.ENTITY_WITHER_SHOOT,
                1.0f,
                1.0f
        );
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void impedirFlechasNormais(EntityShootBowEvent event) {

        if (eh(event.getBow(), ARCO)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void impedirDanoDiretoCabeca(EntityDamageByEntityEvent event) {

        if (!(event.getDamager() instanceof WitherSkull skull)) return;

        if (!ARCO.equals(
                skull.getPersistentDataContainer()
                        .get(itemKey, PersistentDataType.STRING))) {
            return;
        }

        // O dano será aplicado pela explosão personalizada.
        event.setCancelled(true);
    }

    @EventHandler
    public void impactoDaCabeca(ProjectileHitEvent event) {

        if (!(event.getEntity() instanceof WitherSkull skull)) return;

        if (!ARCO.equals(
                skull.getPersistentDataContainer()
                        .get(itemKey, PersistentDataType.STRING))) {
            return;
        }

        org.bukkit.Location impacto = skull.getLocation().clone();

        Entity atirador = skull.getShooter() instanceof Entity entity
                ? entity
                : null;

        skull.getWorld().spawnParticle(
                Particle.EXPLOSION,
                impacto,
                1
        );

        skull.getWorld().playSound(
                impacto,
                Sound.ENTITY_GENERIC_EXPLODE,
                2.0f,
                0.8f
        );

        // Explosão personalizada: atinge entidades, sem destruir blocos.
        for (Entity entity : skull.getWorld().getNearbyEntities(
                impacto, 4.0, 4.0, 4.0)) {

            if (!(entity instanceof LivingEntity alvo)) continue;

            if (atirador != null && entity.equals(atirador)) continue;

            if (entity.getLocation().distanceSquared(impacto) > 16.0) continue;

            if (atirador != null) {
                alvo.damage(8.0, atirador);
            } else {
                alvo.damage(8.0);
            }

            alvo.addPotionEffect(new PotionEffect(
                    PotionEffectType.WITHER,
                    100,
                    0,
                    false,
                    false,
                    true
            ));
        }

        skull.remove();
    }

    // =====================================================
    // BAIACU T
    // =====================================================

    @EventHandler(priority = EventPriority.HIGHEST)
    public void aoConsumirBaiacu(PlayerItemConsumeEvent event) {

        if (!eh(event.getItem(), BAIACU)) return;

        event.setCancelled(true);

        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        long agora = System.currentTimeMillis();

        Long liberadoEm = cooldownBaiacu.get(uuid);

        if (liberadoEm != null && agora < liberadoEm) {

            int ticksRestantes = (int) Math.ceil(
                    (liberadoEm - agora) / 50.0
            );

            player.setCooldown(Material.PUFFERFISH, ticksRestantes);
            player.sendMessage("§cVocê precisa esperar para consumir outro Baiacu T.");
            return;
        }

        // Consome manualmente um Baiacu T.
        ItemStack mao = event.getHand() == EquipmentSlot.OFF_HAND
                ? player.getInventory().getItemInOffHand()
                : player.getInventory().getItemInMainHand();

        if (mao.getAmount() <= 1) {

            if (event.getHand() == EquipmentSlot.OFF_HAND) {
                player.getInventory().setItemInOffHand(
                        new ItemStack(Material.AIR)
                );
            } else {
                player.getInventory().setItemInMainHand(
                        new ItemStack(Material.AIR)
                );
            }

        } else {
            mao.setAmount(mao.getAmount() - 1);
        }

        cooldownBaiacu.put(uuid, agora + TEMPO_BAIACU);
        player.setCooldown(Material.PUFFERFISH, 1200);

        // Efeitos de uma Maçã Dourada Encantada.
        player.addPotionEffect(new PotionEffect(
                PotionEffectType.ABSORPTION, 2400, 3,
                false, false, true
        ));

        player.addPotionEffect(new PotionEffect(
                PotionEffectType.REGENERATION, 400, 1,
                false, false, true
        ));

        player.addPotionEffect(new PotionEffect(
                PotionEffectType.RESISTANCE, 6000, 0,
                false, false, true
        ));

        player.addPotionEffect(new PotionEffect(
                PotionEffectType.FIRE_RESISTANCE, 6000, 0,
                false, false, true
        ));

        // Fome e saturação completas.
        player.setFoodLevel(20);
        player.setSaturation(20.0f);

        // Outros jogadores em até 10 blocos recebem os efeitos negativos.
        for (Entity entity : player.getNearbyEntities(10, 10, 10)) {

            if (!(entity instanceof Player alvo)) continue;
            if (alvo.equals(player)) continue;

            if (alvo.getLocation().distanceSquared(
                    player.getLocation()) > 100.0) continue;

            alvo.addPotionEffect(new PotionEffect(
                    PotionEffectType.POISON, 100, 0,
                    false, false, true
            ));

            alvo.addPotionEffect(new PotionEffect(
                    PotionEffectType.NAUSEA, 100, 0,
                    false, false, true
            ));
        }

        player.getWorld().playSound(
                player.getLocation(),
                Sound.ENTITY_PLAYER_BURP,
                1.0f,
                1.0f
        );

        player.sendMessage(
                "§6Você consumiu o Baiacu T. Próximo consumo em 60 segundos."
        );
    }

    // =====================================================
    // PROTEÇÃO DOS SEIS ARTEFATOS
    // =====================================================

    @EventHandler
    public void protegerDurabilidade(PlayerItemDamageEvent event) {

        if (ehArtefatoProtegido(event.getItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void protegerItemNoChao(EntityDamageEvent event) {

        if (!(event.getEntity() instanceof org.bukkit.entity.Item item)) return;

        if (ehArtefatoProtegido(item.getItemStack())
                && event.getCause() != EntityDamageEvent.DamageCause.VOID) {

            event.setCancelled(true);
        }
    }

    @EventHandler
    public void impedirDesaparecimento(ItemDespawnEvent event) {

        if (ehArtefatoProtegido(event.getEntity().getItemStack())) {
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
        cooldownBaiacu.remove(uuid);
    }
}
