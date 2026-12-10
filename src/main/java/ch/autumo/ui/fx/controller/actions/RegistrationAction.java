/**
 * Copyright (c) 2026 autumo Ltd. Switzerland
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package ch.autumo.ui.fx.controller.actions;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.MessageFormat;
import java.util.Base64;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ch.autumo.ui.Constants;
import ch.autumo.ui.data.CountryData.Country;
import ch.autumo.ui.fx.control.FlagTextField;
import ch.autumo.ui.fx.controller.RegistrationController;
import ch.autumo.ui.license.LicensedApplication;
import ch.autumo.ui.utils.Helper;
import ch.autumo.ui.utils.UI;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Background;
import javafx.scene.layout.BorderPane;
import javafx.stage.FileChooser;


/** 
 * Registration action.
 *
 * <p>Showcase panel: displays the contents of a signed {@code license.json}
 * artifact. No real registration is performed.</p>
 */
public class RegistrationAction extends BaseAction {

	/** Logger. */
	protected final static Logger LOG = LoggerFactory.getLogger(RegistrationAction.class.getName());

	private String licState = null;
    private boolean registered = false;

	private LicensedApplication licApp = null;
	private File selectedLicenseFile = null;

	/**
	 * Default constructor.
	 *
	 * @param licApp licensed app
	 */
	public RegistrationAction(LicensedApplication licApp) {
		this.licApp = licApp;
	}

	@Override
	public void execute() {

        final RegistrationController regController = (RegistrationController) controller;
        regController.getRegProblems().setStyle("-fx-background-color: -fx-control-inner-background;");

        // Country is derived from the selected license artifact; fields are read-only.
        regController.getRegCountryField().setEditable(false);
        regController.getRegCountryField().setFocusTraversable(false);
        regController.getRegFirstName().setEditable(false);
        regController.getRegLastName().setEditable(false);
        regController.getRegCity().setEditable(false);
        regController.getRegCompany().setEditable(false);
        regController.getRegEmail().setEditable(false);

        final String state = licApp.getLicenseProperties() == null ? null
                : licApp.getLicenseProperties().getProperty(LicensedApplication.LIC_STATE);
        licState = state;
        registered = LicensedApplication.REG_STATE_CHCK.equals(licState);

        if (registered) {
        	super.getController().getFooterLabel().setText(
        			MessageFormat.format(
        					Helper.getTranslatedText(app, "Registration.active"),
        					Helper.getTranslatedText(app, "application.name")
        				)
        			);
        	regController.getRegLicenseFileBox().setVisible(false);
        	regController.getRegLicenseFileBox().setManaged(false);
        	if (regController.getRegPaneLicense().getTop() instanceof javafx.scene.Node topNode) {
        		topNode.setVisible(false);
        		topNode.setManaged(false);
        	}
        	regController.removeRegProblems();
        	this.disableFields();
        } else {
        	regController.getRegSelectLicenseFile().setOnAction(_ -> selectLicenseFile());
        	regController.getRegSelectLicenseFile().setOnMouseClicked(_ -> selectLicenseFile());
        	regController.getRegLicenseFileName().setText(Helper.getTranslatedText(app, "reg.noFileSelected"));

        	super.getController().getFooterButton().setText(Helper.getTranslatedText(app, "Registration.okay"));
        	super.getController().getFooterButton().setOnAction(_ -> {
        		mainButtonPressed();
        	});
    		final BorderPane buttons = controller.getFooterButtons();
    		// - Add cancel button
    		final Button cancel = new Button(Helper.getTranslatedText(app, "Registration.cancel"));
    		BorderPane.setMargin(cancel, new Insets(0, 8, 0, 0));
    		cancel.setPrefWidth(100); cancel.setMinWidth(100);
    		cancel.getStyleClass().add("default-info-footer-button");
    		buttons.setCenter(cancel);
    		cancel.setOnAction(_ -> {
    			super.getStage().hide();
        	});
        	super.getController().getFooterLabel().setText(
        			MessageFormat.format(
        					Helper.getTranslatedText(app, "Registration.notactive"),
        					Helper.getTranslatedText(app, "application.name")
        				)
        			);
        	this.installValidation();
        }
	}

	private String jsonString(String json, String key) {
		final java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"" + java.util.regex.Pattern.quote(key) + "\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"").matcher(json);
		return m.find() ? m.group(1).replace("\\\"", "\"") : "";
	}

	/**
	 * Show a country (name + flag) in the read-only country field. The flag is
	 * rendered inside the text field, in front of the text.
	 *
	 * @param countryName country name from the license artifact
	 */
	private void setCountryDisplay(String countryName) {
		final FlagTextField field = ((RegistrationController) controller).getRegCountryField();
		field.clearFlag();
		field.setText("");
		if (countryName == null || countryName.isBlank())
			return;
		for (Country c : Constants.COUNTRY_DATA.getCountries()) {
			if (c.getName() != null && c.getName().equalsIgnoreCase(countryName.trim())) {
				field.setText(c.getName());
				field.setFlagResource(c.getImagePath());
				return;
			}
		}
		// Unknown country: still show the raw license value without a flag.
		field.setText(countryName);
	}

	private void selectLicenseFile() {
		try {
			final RegistrationController regController = (RegistrationController) controller;
			final FileChooser chooser = new FileChooser();
			chooser.setTitle("Select license.json");
			chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("License JSON", "*.json"));
			final javafx.stage.Window owner = regController.getRegSelectLicenseFile().getScene() != null
					? regController.getRegSelectLicenseFile().getScene().getWindow()
					: getStage();
			final File file = chooser.showOpenDialog(owner);
			if (file == null)
				return;
			loadLicenseFile(file);
		} catch (Exception e) {
			LOG.error("Could not read selected license artifact.", e);
			UI.showFineWarningDialog(app, "Could not open/read license file: " + e.getMessage());
		}
	}

	/**
	 * Read a license artifact and fill the registration form.
	 *
	 * @param file license artifact
	 * @return true if the artifact could be read
	 */
	private boolean loadLicenseFile(File file) {
		try {
			final RegistrationController regController = (RegistrationController) controller;
			final String json = Files.readString(file.toPath(), StandardCharsets.UTF_8);
			final String payloadB64 = jsonString(json, "payload_b64");
			if (payloadB64 == null || payloadB64.isBlank()) {
				UI.showFineWarningDialog(app, Helper.getTranslatedText(app, "Registration.validation.license.invalid"));
				return false;
			}
			final String payloadJson = new String(Base64.getDecoder().decode(payloadB64), StandardCharsets.UTF_8);
			regController.getRegFirstName().setText(jsonString(payloadJson, "firstname"));
			regController.getRegLastName().setText(jsonString(payloadJson, "lastname"));
			regController.getRegCompany().setText(jsonString(payloadJson, "company"));
			regController.getRegCity().setText(jsonString(payloadJson, "city"));
			regController.getRegEmail().setText(jsonString(payloadJson, "email"));
			setCountryDisplay(jsonString(payloadJson, "country"));
			selectedLicenseFile = file;
			regController.getRegLicenseFileName().setText(file.getName());
			regController.getRegLicenseFileName().setTooltip(new Tooltip(file.getAbsolutePath()));
			return true;
		} catch (Exception e) {
			LOG.error("Could not read license artifact '" + file + "'.", e);
			UI.showFineWarningDialog(app, "Could not open/read license file: " + e.getMessage());
			return false;
		}
	}

	private void installValidation() {
		final RegistrationController regController = (RegistrationController) controller;
		this.setupProblemOutput(regController);
		// Showcase only: no validation and no real registration.
	}

	private void mainButtonPressed() {
		// Showcase: no real registration is performed.
		if (selectedLicenseFile == null || !selectedLicenseFile.exists()) {
			UI.showFineWarningDialog(app, Helper.getTranslatedText(app, "Registration.validation.license.invalid"));
			return;
		}
		// Intentionally no-op for the public showcase.
	}

	private void setupProblemOutput(RegistrationController regController) {
		final javafx.scene.control.TextArea problems = regController.getRegProblems();
		problems.setEditable(false);
		problems.setPrefHeight(80);
		problems.setBackground(Background.EMPTY);
		problems.setFocusTraversable(false);
		problems.clear();
	}

    private void disableFields() {
        final RegistrationController regController = (RegistrationController) controller;
    	regController.getRegFirstName().setEditable(false);
    	regController.getRegLastName().setEditable(false);
    	regController.getRegCity().setEditable(false);
    	regController.getRegCompany().setEditable(false);
    	regController.getRegEmail().setEditable(false);
    	regController.getRegCountryField().setEditable(false);
    	regController.getRegSelectLicenseFile().setVisible(false);
    	regController.getRegSelectLicenseFile().setManaged(false);
    	regController.getRegLicenseFileName().setVisible(false);
    	regController.getRegLicenseFileName().setManaged(false);
    	if (regController.getRegPaneLicense().getTop() instanceof javafx.scene.Node topNode) {
    		topNode.setVisible(false);
    		topNode.setManaged(false);
    	}
    }

}
