package org.ldv.chatbot.controller.admin

import org.ldv.chatbot.model.dao.FournisseurIADAO
import org.ldv.chatbot.model.dao.ModeleIADAO
import org.ldv.chatbot.model.entity.ModeleIA
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.mvc.support.RedirectAttributes

@Controller
@RequestMapping("/modeles")
class AdminModeleIAController(
    private val modeleIADAO: ModeleIADAO,
    private val fournisseurIADAO: FournisseurIADAO
) {
    @GetMapping
    fun index(model: Model): String {
        model.addAttribute("modeles", modeleIADAO.findAll())
        return "model/index"
    }

    @GetMapping("/nouveau")
    fun newModel(model: Model): String {
        model.addAttribute("fournisseurs", fournisseurIADAO.findAll())
        model.addAttribute("modele", ModeleIA(
            nom = "", urlAPI = "", description = "", cheminLogo = ""
        ))
        return "model/create"
    }

    @PostMapping
    fun create(
        @RequestParam nom: String,
        @RequestParam urlAPI: String,
        @RequestParam(required = false, defaultValue = "") description: String,
        @RequestParam(required = false, defaultValue = "") cheminLogo: String,
        @RequestParam fournisseurIAId: Long,
        redirectAttributes: RedirectAttributes
    ): String {
        validateModelFields(nom, urlAPI)
        val fournisseur = fournisseurIADAO.findById(fournisseurIAId)
            .orElseThrow { ResponseStatusException(HttpStatus.BAD_REQUEST, "Fournisseur IA introuvable") }

        modeleIADAO.save(ModeleIA(
            nom = nom.trim(),
            urlAPI = urlAPI.trim(),
            description = description.trim(),
            cheminLogo = cheminLogo.trim(),
            fourniseurIA = fournisseur
        ))
        redirectAttributes.addFlashAttribute("succes", "Le modèle IA a été créé avec succès.")
        return "redirect:/modeles"
    }

    @GetMapping("/{id}")
    fun detail(@PathVariable id: Long, model: Model): String {
        model.addAttribute("modele", findModel(id))
        return "model/detail"
    }

    @GetMapping("/{id}/modifier")
    fun edit(@PathVariable id: Long, model: Model): String {
        model.addAttribute("modele", findModel(id))
        model.addAttribute("fournisseurs", fournisseurIADAO.findAll())
        return "model/edit"
    }

    @PostMapping("/{id}")
    fun update(
        @PathVariable id: Long,
        @RequestParam nom: String,
        @RequestParam urlAPI: String,
        @RequestParam(required = false, defaultValue = "") description: String,
        @RequestParam(required = false, defaultValue = "") cheminLogo: String,
        @RequestParam fournisseurIAId: Long,
        redirectAttributes: RedirectAttributes
    ): String {
        validateModelFields(nom, urlAPI)
        val modele = findModel(id)
        val fournisseur = fournisseurIADAO.findById(fournisseurIAId)
            .orElseThrow { ResponseStatusException(HttpStatus.BAD_REQUEST, "Fournisseur IA introuvable") }

        modele.nom = nom.trim()
        modele.urlAPI = urlAPI.trim()
        modele.description = description.trim()
        modele.cheminLogo = cheminLogo.trim()
        modele.fourniseurIA = fournisseur
        modeleIADAO.save(modele)

        redirectAttributes.addFlashAttribute("succes", "Le modèle IA a été modifié avec succès.")
        return "redirect:/modeles"
    }

    @PostMapping("/{id}/supprimer")
    fun delete(@PathVariable id: Long, redirectAttributes: RedirectAttributes): String {
        val modele = findModel(id)
        try {
            modeleIADAO.delete(modele)
            modeleIADAO.flush()
            redirectAttributes.addFlashAttribute("succes", "Le modèle IA a été supprimé.")
        } catch (_: DataIntegrityViolationException) {
            redirectAttributes.addFlashAttribute(
                "erreur", "Ce modèle ne peut pas être supprimé car il est encore utilisé."
            )
        }
        return "redirect:/modeles"
    }

    private fun findModel(id: Long): ModeleIA =
        modeleIADAO.findById(id).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "Modèle IA introuvable")
        }

    private fun validateModelFields(nom: String, urlAPI: String) {
        if (nom.isBlank() || urlAPI.isBlank()) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nom et l'URL de l'API sont obligatoires.")
        }
        if (!urlAPI.trim().startsWith("https://") && !urlAPI.trim().startsWith("http://")) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "L'URL de l'API doit commencer par http:// ou https://.")
        }
    }
}
